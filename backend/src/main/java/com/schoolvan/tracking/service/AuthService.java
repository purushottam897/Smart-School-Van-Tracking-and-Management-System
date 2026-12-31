package com.schoolvan.tracking.service;

import com.schoolvan.tracking.config.AppProperties;
import com.schoolvan.tracking.dto.AuthDtos.*;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import com.schoolvan.tracking.security.JwtService;
import com.schoolvan.tracking.security.RateLimitService;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_FAILED_LOGINS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final ParentRepository parentRepository;
    private final StudentRepository studentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpService otpService;
    private final RateLimitService rateLimitService;
    private final AuditService auditService;
    private final AppProperties properties;

    public AuthService(
            UserRepository userRepository,
            ParentRepository parentRepository,
            StudentRepository studentRepository,
            ParentStudentRepository parentStudentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            OtpService otpService,
            RateLimitService rateLimitService,
            AuditService auditService,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.parentRepository = parentRepository;
        this.studentRepository = studentRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpService = otpService;
        this.rateLimitService = rateLimitService;
        this.auditService = auditService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String ip) {
        rateLimitService.checkAllowed("login:" + ip, properties.rateLimit().authMaxPerMinute());
        String identifier = req.identifier().trim();
        User user = userRepository.findByEmailIgnoreCaseOrMobileNumber(identifier, identifier)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email/mobile or password."));

        if (user.getStatus() == UserStatus.LOCKED) {
            if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
                throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "Account temporarily locked due to repeated failed attempts. Try again later.");
            }
            user.setStatus(UserStatus.ACTIVE);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PENDING_VERIFICATION", "Please complete OTP verification before signing in.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "This account is deactivated. Contact the school administrator.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int fails = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(fails);
            if (fails >= MAX_FAILED_LOGINS) {
                user.setStatus(UserStatus.LOCKED);
                user.setLockedUntil(Instant.now().plus(LOCK_DURATION));
            }
            userRepository.save(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email/mobile or password.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String token = jwtService.generateAccessToken(user);
        return new AuthResponse(token, "Bearer", jwtService.getAccessExpirationMs(), toSummary(user));
    }

    @Transactional
    public AuthResponse registerParent(ParentRegisterRequest req, String ip) {
        rateLimitService.checkAllowed("reg:" + ip, properties.rateLimit().authMaxPerMinute());
        if (!req.password().equals(req.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match.");
        }

        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedMobile = normalizePhone(req.mobileNumber());

        Student student = studentRepository.findByStudentCodeIgnoreCase(req.studentCode().trim())
                .filter(Student::isActive)
                .orElse(null);

        boolean matched = student != null && matchesAuthorizedParent(student, normalizedEmail, normalizedMobile);
        if (!matched) {
            // Generic error to prevent leaking whether a Student ID exists
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VERIFICATION_FAILED",
                    "Verification failed. The Student ID, email, and mobile number do not match our registered records."
            );
        }

        // Prevent duplicate unauthorized registration if email already belongs to a non-parent or already linked parent
        Optional<User> existing = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existing.isPresent() && existing.get().getRole() != Role.PARENT) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        if (existing.isPresent()) {
            Parent p = parentRepository.findByUserId(existing.get().getId()).orElse(null);
            if (p != null && parentStudentRepository.existsByParentIdAndStudentIdAndStatus(p.getId(), student.getId(), LinkStatus.ACTIVE)) {
                throw new ApiException(HttpStatus.CONFLICT, "This parent account is already linked to the specified student.");
            }
        }

        if (existing.isEmpty() && userRepository.existsByMobileNumber(req.mobileNumber().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this mobile number already exists.");
        }

        long activeParents = parentStudentRepository.countByStudentIdAndStatus(student.getId(), LinkStatus.ACTIVE);
        if (activeParents >= 2) {
            throw new ApiException(HttpStatus.CONFLICT, "Maximum of two authorized parent accounts are already linked to this student. Contact Admin.");
        }

        User user = existing.orElse(null);
        if (user == null) {
            user = new User();
            user.setEmail(normalizedEmail);
            user.setMobileNumber(req.mobileNumber().trim());
            user.setFullName(req.parentName().trim());
            user.setPasswordHash(passwordEncoder.encode(req.password()));
            user.setRole(Role.PARENT);
            user.setStatus(UserStatus.ACTIVE);
            user.setPasswordChangedAt(Instant.now());
            user = userRepository.save(user);
        } else {
            if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "An account with this email already exists. Please sign in and use 'Link Another Child'.");
            }
            user.setStatus(UserStatus.ACTIVE);
            user = userRepository.save(user);
        }

        User savedUser = user;
        Parent parent = parentRepository.findByUserId(savedUser.getId()).orElseGet(() -> {
            Parent p = new Parent();
            p.setUser(savedUser);
            return p;
        });
        parent.setVerified(true);
        parent.setVerifiedAt(Instant.now());
        parent = parentRepository.save(parent);

        linkStudentIfAllowed(parent, student, LinkedVia.OTP_VERIFICATION);
        auditService.record(savedUser, "PARENT_REGISTERED", "PARENT_STUDENT", student.getId(),
                "Parent registered with matched Student ID/contact (OTP disabled) and linked to " + student.getStudentCode(), ip);

        String token = jwtService.generateAccessToken(savedUser);
        return new AuthResponse(token, "Bearer", jwtService.getAccessExpirationMs(), toSummary(savedUser));
    }

    @Transactional
    public AuthResponse verifyOtp(VerifyOtpRequest req, String ip) {
        rateLimitService.checkAllowed("otp:" + ip, properties.rateLimit().otpMaxPerMinute());
        OtpPurpose purpose;
        try {
            purpose = OtpPurpose.valueOf(req.purpose().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported OTP purpose.");
        }
        if (purpose == OtpPurpose.PASSWORD_RESET) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use /api/auth/reset-password for password reset OTP verification.");
        }

        OtpVerification otp = otpService.verifyAndConsume(req.email(), purpose, req.otp());
        Student student = otp.getStudent();
        if (student == null || !student.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Associated student record is no longer active.");
        }

        User user = userRepository.findByEmailIgnoreCase(otp.getTargetEmail()).orElse(null);
        if (user == null) {
            user = new User();
            user.setEmail(otp.getTargetEmail());
            user.setMobileNumber(otp.getTargetMobile());
            user.setFullName(otp.getPendingFullName() == null ? "Parent" : otp.getPendingFullName());
            user.setPasswordHash(otp.getPendingPasswordHash());
            user.setRole(Role.PARENT);
            user.setStatus(UserStatus.ACTIVE);
            user.setPasswordChangedAt(Instant.now());
            user = userRepository.save(user);
        } else if (user.getRole() != Role.PARENT) {
            throw new ApiException(HttpStatus.CONFLICT, "Email belongs to a non-parent role.");
        } else {
            user.setStatus(UserStatus.ACTIVE);
            userRepository.save(user);
        }

        User savedUser = user;
        Parent parent = parentRepository.findByUserId(savedUser.getId()).orElseGet(() -> {
            Parent p = new Parent();
            p.setUser(savedUser);
            return p;
        });
        parent.setVerified(true);
        parent.setVerifiedAt(Instant.now());
        parent = parentRepository.save(parent);

        linkStudentIfAllowed(parent, student, LinkedVia.OTP_VERIFICATION);
        auditService.record(savedUser, "PARENT_OTP_VERIFIED", "PARENT_STUDENT", student.getId(),
                "Parent verified via OTP and linked to student " + student.getStudentCode(), ip);

        String token = jwtService.generateAccessToken(savedUser);
        return new AuthResponse(token, "Bearer", jwtService.getAccessExpirationMs(), toSummary(savedUser));
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest req, String ip) {
        rateLimitService.checkAllowed("forgot:" + ip, properties.rateLimit().otpMaxPerMinute());
        // Always return generic message to avoid user enumeration
        userRepository.findByEmailIgnoreCase(req.email().trim().toLowerCase()).ifPresent(user -> {
            if (user.getStatus() == UserStatus.ACTIVE || user.getStatus() == UserStatus.LOCKED) {
                otpService.issueOtp(null, user.getEmail(), user.getMobileNumber(),
                        OtpPurpose.PASSWORD_RESET, user.getFullName(), null, ip);
            }
        });
        return new MessageResponse("If an eligible account matches that email, a password reset OTP has been sent.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req, String ip) {
        rateLimitService.checkAllowed("reset:" + ip, properties.rateLimit().otpMaxPerMinute());
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match.");
        }
        OtpVerification otp = otpService.verifyAndConsume(req.email(), OtpPurpose.PASSWORD_RESET, req.otp());
        User user = userRepository.findByEmailIgnoreCase(otp.getTargetEmail())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid reset request."));
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        if (user.getStatus() == UserStatus.LOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);
        auditService.record(user, "PASSWORD_RESET", "USER", user.getId(), "User reset password via OTP", ip);
        return new MessageResponse("Password has been reset successfully. You can now sign in.");
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toSummary(user);
    }

    @Transactional
    public UserSummary updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        user.setFullName(req.fullName().trim());
        if (req.mobileNumber() != null && !req.mobileNumber().isBlank()) {
            String mobile = normalizePhone(req.mobileNumber());
            if (!mobile.equals(user.getMobileNumber()) && userRepository.existsByMobileNumber(mobile)) {
                throw new ApiException(HttpStatus.CONFLICT, "Mobile number is already in use.");
            }
            user.setMobileNumber(mobile);
        }
        userRepository.save(user);
        if (user.getRole() == Role.PARENT && req.address() != null) {
            parentRepository.findByUserId(userId).ifPresent(p -> {
                p.setAddress(req.address().trim());
                parentRepository.save(p);
            });
        }
        return toSummary(user);
    }

    @Transactional
    public MessageResponse changePassword(Long userId, ChangePasswordRequest req, String ip) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password and confirm password do not match.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);
        auditService.record(user, "PASSWORD_CHANGED", "USER", user.getId(), "User changed own password", ip);
        return new MessageResponse("Password updated successfully.");
    }

    private void linkStudentIfAllowed(Parent parent, Student student, LinkedVia linkedVia) {
        Optional<ParentStudent> existingLink = parentStudentRepository.findByParentIdAndStudentId(parent.getId(), student.getId());
        if (existingLink.isPresent()) {
            ParentStudent ps = existingLink.get();
            if (ps.getStatus() == LinkStatus.ACTIVE) return;
            long activeCount = parentStudentRepository.countByStudentIdAndStatus(student.getId(), LinkStatus.ACTIVE);
            if (activeCount >= 2) {
                throw new ApiException(HttpStatus.CONFLICT, "Student already has two active parent links.");
            }
            ps.setStatus(LinkStatus.ACTIVE);
            ps.setRevokedAt(null);
            ps.setLinkedVia(linkedVia);
            parentStudentRepository.save(ps);
            return;
        }
        long activeCount = parentStudentRepository.countByStudentIdAndStatus(student.getId(), LinkStatus.ACTIVE);
        if (activeCount >= 2) {
            throw new ApiException(HttpStatus.CONFLICT, "Student already has two active parent links.");
        }
        ParentStudent ps = new ParentStudent();
        ps.setParent(parent);
        ps.setStudent(student);
        ps.setRelationshipType(RelationshipType.GUARDIAN);
        ps.setPrimary(activeCount == 0);
        ps.setStatus(LinkStatus.ACTIVE);
        ps.setLinkedVia(linkedVia);
        parentStudentRepository.save(ps);
    }

    public static boolean matchesAuthorizedParent(Student student, String emailLower, String rawMobile) {
        String normalizedMobile = normalizePhone(rawMobile);
        boolean primaryMatch = student.getExpectedParentEmail() != null
                && student.getExpectedParentMobile() != null
                && student.getExpectedParentEmail().trim().equalsIgnoreCase(emailLower)
                && normalizePhone(student.getExpectedParentMobile()).equals(normalizedMobile);
        boolean secondaryMatch = student.getSecondaryParentEmail() != null
                && student.getSecondaryParentMobile() != null
                && student.getSecondaryParentEmail().trim().equalsIgnoreCase(emailLower)
                && normalizePhone(student.getSecondaryParentMobile()).equals(normalizedMobile);
        return primaryMatch || secondaryMatch;
    }

    public static String normalizePhone(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        // Treat +91XXXXXXXXXX / 91XXXXXXXXXX identically to 10-digit XXXXXXXXXX
        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits.substring(2);
        }
        return digits;
    }

    public static UserSummary toSummary(User u) {
        return new UserSummary(u.getId(), u.getFullName(), u.getEmail(), u.getMobileNumber(), u.getRole(), u.getStatus(), u.getLastLoginAt());
    }
}
