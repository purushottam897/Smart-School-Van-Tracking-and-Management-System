package com.schoolvan.tracking.service;

import com.schoolvan.tracking.config.AppProperties;
import com.schoolvan.tracking.entity.Enums.OtpPurpose;
import com.schoolvan.tracking.entity.OtpVerification;
import com.schoolvan.tracking.entity.Student;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.OtpVerificationRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates CSPRNG 6-digit OTPs, stores ONLY BCrypt hashes in MySQL,
 * enforces expiry and attempt limits, and dispatches via dev log (local only) or SMTP.
 */
@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpVerificationRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final JavaMailSender mailSender;

    public OtpService(
            OtpVerificationRepository otpRepository,
            PasswordEncoder passwordEncoder,
            AppProperties properties,
            @Autowired(required = false) JavaMailSender mailSender
    ) {
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.mailSender = mailSender;
    }

    @Transactional
    public void issueOtp(
            Student student,
            String email,
            String mobile,
            OtpPurpose purpose,
            String pendingFullName,
            String pendingPasswordHash,
            String ip
    ) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        OtpVerification record = new OtpVerification();
        record.setStudent(student);
        record.setTargetEmail(email.trim().toLowerCase());
        record.setTargetMobile(mobile.trim());
        record.setPurpose(purpose);
        record.setOtpHash(passwordEncoder.encode(code));
        record.setMaxAttempts(Math.max(1, properties.otp().maxAttempts()));
        record.setExpiresAt(Instant.now().plus(Duration.ofMinutes(Math.max(1, properties.otp().expiryMinutes()))));
        record.setPendingFullName(pendingFullName);
        record.setPendingPasswordHash(pendingPasswordHash);
        record.setRequestIp(ip);
        otpRepository.save(record);

        deliverOtp(record.getTargetEmail(), purpose, code);
    }

    @Transactional
    public OtpVerification verifyAndConsume(String email, OtpPurpose purpose, String rawOtp) {
        OtpVerification record = otpRepository
                .findFirstByTargetEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
                        email.trim().toLowerCase(), purpose)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Invalid or expired OTP."));

        if (record.getExpiresAt().isBefore(Instant.now())) {
            record.setConsumedAt(Instant.now());
            otpRepository.save(record);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", "OTP has expired. Please request a new one.");
        }
        if (record.getAttemptCount() >= record.getMaxAttempts()) {
            record.setConsumedAt(Instant.now());
            otpRepository.save(record);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_LOCKED", "Maximum OTP attempts exceeded. Request a new OTP.");
        }

        if (!passwordEncoder.matches(rawOtp.trim(), record.getOtpHash())) {
            record.setAttemptCount(record.getAttemptCount() + 1);
            otpRepository.save(record);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Invalid OTP code.");
        }

        Instant now = Instant.now();
        record.setVerifiedAt(now);
        record.setConsumedAt(now);
        return otpRepository.save(record);
    }

    private void deliverOtp(String email, OtpPurpose purpose, String code) {
        String mode = properties.otp().deliveryMode();
        if ("smtp".equalsIgnoreCase(mode)) {
            if (mailSender == null) {
                throw new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP_PROVIDER_UNAVAILABLE",
                        "SMTP OTP delivery is not configured on the server."
                );
            }
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(properties.otp().fromEmail());
            msg.setTo(email);
            msg.setSubject("School Van Tracking - Verification Code");
            msg.setText("Your verification code for " + purpose.name() + " is: " + code
                    + "\nThis code expires in " + properties.otp().expiryMinutes() + " minutes."
                    + "\nDo not share this code with anyone.");
            mailSender.send(msg);
            return;
        }
        // Strictly dev_log local development mode — never expose OTP in API responses!
        log.info("[DEV OTP] Purpose={} Email={} Code={} (expires in {} min)",
                purpose, email, code, properties.otp().expiryMinutes());
    }
}
