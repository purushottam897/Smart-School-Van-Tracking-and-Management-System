package com.schoolvan.tracking.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.schoolvan.tracking.config.FirebaseConfig;
import com.schoolvan.tracking.dto.OperationsDtos.NotificationDto;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists deduplicated in-app notifications, streams them over user-scoped WebSocket queues,
 * and delivers FCM push notifications whenever Firebase is configured and a parent token exists.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationLogRepository logRepository;
    private final ParentRepository parentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final FirebaseConfig firebaseConfig;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationLogRepository logRepository,
            ParentRepository parentRepository,
            ParentStudentRepository parentStudentRepository,
            SimpMessagingTemplate messagingTemplate,
            FirebaseConfig firebaseConfig
    ) {
        this.notificationRepository = notificationRepository;
        this.logRepository = logRepository;
        this.parentRepository = parentRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.messagingTemplate = messagingTemplate;
        this.firebaseConfig = firebaseConfig;
    }

    @Transactional
    public void notifyParentsOfStudent(
            Student student,
            Ride ride,
            NotificationType type,
            String title,
            String message,
            String dedupSuffix
    ) {
        List<ParentStudent> links = parentStudentRepository.findActiveByStudentId(student.getId());
        for (ParentStudent link : links) {
            Parent parent = link.getParent();
            if (!parent.isNotificationsEnabled()) continue;
            String dedupKey = dedupSuffix == null ? null : String.format(
                    "ride:%s:student:%d:parent:%d:%s:%s",
                    ride == null ? "none" : ride.getId(),
                    student.getId(),
                    parent.getId(),
                    type.name(),
                    dedupSuffix
            );
            sendToUser(parent.getUser(), parent, ride, student, type, title, message, dedupKey);
        }
    }

    @Transactional
    public void sendToUser(
            User recipient,
            Parent parentProfile,
            Ride ride,
            Student student,
            NotificationType type,
            String title,
            String message,
            String dedupKey
    ) {
        if (dedupKey != null && notificationRepository.existsByDedupKey(dedupKey)) {
            return; // Prevent duplicate alerts
        }
        Notification notif = new Notification();
        notif.setRecipientUser(recipient);
        notif.setRide(ride);
        notif.setStudent(student);
        notif.setNotificationType(type);
        notif.setTitle(title.length() > 160 ? title.substring(0, 160) : title);
        notif.setMessage(message.length() > 600 ? message.substring(0, 600) : message);
        notif.setDedupKey(dedupKey);
        notif = notificationRepository.save(notif);

        saveLog(notif, NotificationChannel.IN_APP, DeliveryStatus.SENT, null, null);

        NotificationDto dto = toDto(notif);
        try {
            messagingTemplate.convertAndSendToUser(recipient.getEmail(), "/queue/notifications", dto);
            saveLog(notif, NotificationChannel.WEBSOCKET, DeliveryStatus.SENT, null, null);
        } catch (Exception ex) {
            saveLog(notif, NotificationChannel.WEBSOCKET, DeliveryStatus.FAILED, null, truncate(ex.getMessage()));
        }

        if (parentProfile != null) {
            attemptFcm(notif, parentProfile);
        }
    }

    private void attemptFcm(Notification notif, Parent parent) {
        if (!firebaseConfig.isInitialized()) {
            saveLog(notif, NotificationChannel.FCM, DeliveryStatus.SKIPPED_NO_TOKEN, null, "FCM not enabled/configured");
            return;
        }
        String token = parent.getFcmToken();
        if (token == null || token.isBlank()) {
            saveLog(notif, NotificationChannel.FCM, DeliveryStatus.SKIPPED_NO_TOKEN, null, "No device FCM token registered");
            return;
        }
        try {
            Message fcmMsg = Message.builder()
                    .setToken(token)
                    .setNotification(com.google.firebase.messaging.Notification.builder()
                            .setTitle(notif.getTitle())
                            .setBody(notif.getMessage())
                            .build())
                    .putData("notificationId", String.valueOf(notif.getId()))
                    .putData("type", notif.getNotificationType().name())
                    .build();
            String msgId = FirebaseMessaging.getInstance().send(fcmMsg);
            saveLog(notif, NotificationChannel.FCM, DeliveryStatus.SENT, msgId, null);
        } catch (Exception ex) {
            log.warn("FCM push failed for notification {}: {}", notif.getId(), ex.getMessage());
            saveLog(notif, NotificationChannel.FCM, DeliveryStatus.FAILED, null, truncate(ex.getMessage()));
        }
    }

    private void saveLog(Notification n, NotificationChannel ch, DeliveryStatus st, String msgId, String err) {
        NotificationLog l = new NotificationLog();
        l.setNotification(n);
        l.setChannel(ch);
        l.setDeliveryStatus(st);
        l.setProviderMessageId(msgId);
        l.setErrorMessage(err);
        logRepository.save(l);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getForUser(Long userId) {
        return notificationRepository.findTop100ByRecipientUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public NotificationDto markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            notificationRepository.save(n);
        }
        return toDto(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> list = notificationRepository.findTop100ByRecipientUserIdOrderByCreatedAtDesc(userId);
        Instant now = Instant.now();
        int count = 0;
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
                n.setReadAt(now);
                notificationRepository.save(n);
                count++;
            }
        }
        return count;
    }

    private String truncate(String s) {
        if (s == null) return null;
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    public NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getRide() == null ? null : n.getRide().getId(),
                n.getStudent() == null ? null : n.getStudent().getId(),
                n.getNotificationType(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }
}
