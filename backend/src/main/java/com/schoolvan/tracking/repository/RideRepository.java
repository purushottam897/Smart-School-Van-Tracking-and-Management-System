package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Enums.RideStatus;
import com.schoolvan.tracking.entity.Ride;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideRepository extends JpaRepository<Ride, Long> {
    Optional<Ride> findFirstByDriverIdAndStatusOrderByStartedAtDesc(Long driverId, RideStatus status);
    Optional<Ride> findFirstByRouteIdAndStatusOrderByStartedAtDesc(Long routeId, RideStatus status);
    long countByStatus(RideStatus status);

    @Query("SELECT r FROM Ride r JOIN FETCH r.route JOIN FETCH r.van JOIN FETCH r.driver d JOIN FETCH d.user " +
           "WHERE r.driver.id = :driverId ORDER BY r.createdAt DESC")
    List<Ride> findByDriverIdOrderByCreatedAtDesc(@Param("driverId") Long driverId);

    @Query("SELECT r FROM Ride r JOIN FETCH r.route JOIN FETCH r.van JOIN FETCH r.driver d JOIN FETCH d.user " +
           "WHERE r.route.id = :routeId ORDER BY r.createdAt DESC")
    List<Ride> findByRouteIdOrderByCreatedAtDesc(@Param("routeId") Long routeId);

    @Query("SELECT r FROM Ride r JOIN FETCH r.route JOIN FETCH r.van JOIN FETCH r.driver d JOIN FETCH d.user " +
           "ORDER BY r.createdAt DESC")
    List<Ride> findAllWithDetails();

    @Query("SELECT r FROM Ride r JOIN FETCH r.route JOIN FETCH r.van JOIN FETCH r.driver d JOIN FETCH d.user " +
           "WHERE r.id = :id")
    Optional<Ride> findByIdWithDetails(@Param("id") Long id);
}
