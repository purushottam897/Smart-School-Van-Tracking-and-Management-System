package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.RideLocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideLocationRepository extends JpaRepository<RideLocation, Long> {
    List<RideLocation> findTop50ByRideIdOrderByRecordedAtDesc(Long rideId);
}
