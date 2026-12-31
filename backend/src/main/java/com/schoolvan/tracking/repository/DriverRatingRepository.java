package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.DriverRating;
import com.schoolvan.tracking.entity.Enums.ModerationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DriverRatingRepository extends JpaRepository<DriverRating, Long> {
    boolean existsByRideIdAndParentId(Long rideId, Long parentId);
    Optional<DriverRating> findByRideIdAndParentId(Long rideId, Long parentId);

    @Query("SELECT r FROM DriverRating r JOIN FETCH r.driver d JOIN FETCH d.user JOIN FETCH r.parent p JOIN FETCH p.user " +
           "JOIN FETCH r.ride ri JOIN FETCH ri.route ORDER BY r.createdAt DESC")
    List<DriverRating> findAllWithDetails();

    @Query("SELECT r FROM DriverRating r JOIN FETCH r.parent p JOIN FETCH p.user JOIN FETCH r.ride ri " +
           "WHERE r.driver.id = :driverId AND r.moderationStatus = :status ORDER BY r.createdAt DESC")
    List<DriverRating> findByDriverAndStatus(@Param("driverId") Long driverId, @Param("status") ModerationStatus status);

    @Query("SELECT AVG(r.rating), COUNT(r) FROM DriverRating r WHERE r.driver.id = :driverId AND r.moderationStatus = 'VISIBLE'")
    List<Object[]> computeVisibleAggregate(@Param("driverId") Long driverId);
}
