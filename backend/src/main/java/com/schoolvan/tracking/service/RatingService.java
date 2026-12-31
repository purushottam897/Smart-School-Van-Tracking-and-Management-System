package com.schoolvan.tracking.service;

import com.schoolvan.tracking.dto.OperationsDtos.DriverRatingResponse;
import com.schoolvan.tracking.dto.OperationsDtos.ModerateRatingRequest;
import com.schoolvan.tracking.dto.OperationsDtos.SubmitRatingRequest;
import com.schoolvan.tracking.entity.Driver;
import com.schoolvan.tracking.entity.DriverRating;
import com.schoolvan.tracking.entity.Enums.ModerationStatus;
import com.schoolvan.tracking.entity.Enums.RideStatus;
import com.schoolvan.tracking.entity.Parent;
import com.schoolvan.tracking.entity.Ride;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RatingService {

    private final DriverRatingRepository ratingRepository;
    private final RideRepository rideRepository;
    private final ParentRepository parentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final DriverRepository driverRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public RatingService(
            DriverRatingRepository ratingRepository,
            RideRepository rideRepository,
            ParentRepository parentRepository,
            ParentStudentRepository parentStudentRepository,
            DriverRepository driverRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.ratingRepository = ratingRepository;
        this.rideRepository = rideRepository;
        this.parentRepository = parentRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.driverRepository = driverRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public DriverRatingResponse submitParentRating(Long parentUserId, SubmitRatingRequest req) {
        Parent parent = parentRepository.findByUserId(parentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Parent profile required to submit a rating."));
        Ride ride = rideRepository.findByIdWithDetails(req.rideId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));

        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You can only rate a driver after the ride is completed.");
        }
        if (ride.getDriver().getUser().getId().equals(parentUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Drivers cannot rate themselves.");
        }
        if (!parentStudentRepository.isParentAuthorizedForRoute(parentUserId, ride.getRoute().getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only parents linked to this ride can rate the driver.");
        }
        if (ratingRepository.existsByRideIdAndParentId(ride.getId(), parent.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already rated this ride.");
        }

        DriverRating rating = new DriverRating();
        rating.setRide(ride);
        rating.setDriver(ride.getDriver());
        rating.setParent(parent);
        rating.setRating(req.rating().byteValue());
        rating.setFeedback(req.feedback() == null || req.feedback().isBlank() ? null : req.feedback().trim());
        rating.setModerationStatus(ModerationStatus.VISIBLE);
        rating = ratingRepository.saveAndFlush(rating);

        recalculateDriverAverage(ride.getDriver().getId());
        return toResponse(rating);
    }

    @Transactional(readOnly = true)
    public List<DriverRatingResponse> listAllRatings() {
        return ratingRepository.findAllWithDetails().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DriverRatingResponse> listVisibleForDriver(Long driverId) {
        return ratingRepository.findByDriverAndStatus(driverId, ModerationStatus.VISIBLE).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public DriverRatingResponse moderateRating(Long ratingId, ModerateRatingRequest req, Long adminUserId, String ip) {
        DriverRating r = ratingRepository.findById(ratingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rating not found"));
        r.setModerationStatus(req.moderationStatus());
        r.setFlagged(req.flagged());
        r.setModeratedByAdmin(userRepository.findById(adminUserId).orElse(null));
        r.setModeratedAt(Instant.now());
        r = ratingRepository.saveAndFlush(r);

        recalculateDriverAverage(r.getDriver().getId());
        auditService.record(adminUserId, "RATING_MODERATED", "DRIVER_RATING", r.getId(),
                "Set rating #" + r.getId() + " status to " + req.moderationStatus(), ip);
        return toResponse(r);
    }

    private void recalculateDriverAverage(Long driverId) {
        List<Object[]> rows = ratingRepository.computeVisibleAggregate(driverId);
        double avg = 0.0;
        int count = 0;
        if (!rows.isEmpty() && rows.get(0) != null) {
            Object[] row = rows.get(0);
            if (row[0] instanceof Number n) avg = n.doubleValue();
            if (row[1] instanceof Number c) count = c.intValue();
        }
        Driver driver = driverRepository.findById(driverId).orElseThrow();
        driver.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        driver.setRatingCount(count);
        driverRepository.save(driver);
    }

    public DriverRatingResponse toResponse(DriverRating r) {
        return new DriverRatingResponse(
                r.getId(),
                r.getRide().getId(),
                r.getRide().getRideDate(),
                r.getRide().getRoute().getName(),
                r.getDriver().getId(),
                r.getDriver().getUser().getFullName(),
                r.getParent().getId(),
                r.getParent().getUser().getFullName(),
                Byte.toUnsignedInt(r.getRating()),
                r.getFeedback(),
                r.isFlagged(),
                r.getModerationStatus(),
                r.getCreatedAt()
        );
    }
}
