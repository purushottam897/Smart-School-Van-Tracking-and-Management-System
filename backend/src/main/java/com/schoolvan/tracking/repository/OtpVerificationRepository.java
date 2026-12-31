package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Enums.OtpPurpose;
import com.schoolvan.tracking.entity.OtpVerification;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findFirstByTargetEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            String targetEmail, OtpPurpose purpose);
}
