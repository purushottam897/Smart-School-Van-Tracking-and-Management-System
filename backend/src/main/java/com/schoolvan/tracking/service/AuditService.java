package com.schoolvan.tracking.service;

import com.schoolvan.tracking.entity.AuditLog;
import com.schoolvan.tracking.entity.User;
import com.schoolvan.tracking.repository.AuditLogRepository;
import com.schoolvan.tracking.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void record(Long actorUserId, String action, String entityType, Long entityId, String summary, String ip) {
        AuditLog log = new AuditLog();
        if (actorUserId != null) {
            userRepository.findById(actorUserId).ifPresent(user -> {
                log.setActorUser(user);
                log.setActorRole(user.getRole().name());
            });
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setSummary(summary.length() > 500 ? summary.substring(0, 500) : summary);
        log.setIpAddress(ip);
        auditLogRepository.save(log);
    }

    @Transactional
    public void record(User actor, String action, String entityType, Long entityId, String summary, String ip) {
        AuditLog log = new AuditLog();
        if (actor != null) {
            log.setActorUser(actor);
            log.setActorRole(actor.getRole().name());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setSummary(summary.length() > 500 ? summary.substring(0, 500) : summary);
        log.setIpAddress(ip);
        auditLogRepository.save(log);
    }
}
