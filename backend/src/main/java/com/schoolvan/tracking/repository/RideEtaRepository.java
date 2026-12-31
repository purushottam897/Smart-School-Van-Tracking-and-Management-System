package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.RideEta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideEtaRepository extends JpaRepository<RideEta, Long> {
    Optional<RideEta> findByRideIdAndRouteStopId(Long rideId, Long routeStopId);

    @Query("SELECT e FROM RideEta e JOIN FETCH e.routeStop rs WHERE e.ride.id = :rideId ORDER BY rs.stopOrder ASC")
    List<RideEta> findByRideIdWithStop(@Param("rideId") Long rideId);
}
