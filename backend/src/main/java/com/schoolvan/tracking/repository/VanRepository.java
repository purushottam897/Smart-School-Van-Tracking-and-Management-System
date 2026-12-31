package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Van;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VanRepository extends JpaRepository<Van, Long> {
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    Optional<Van> findByAssignedDriverId(Long driverId);
    long countByActiveTrue();

    @Query("SELECT v FROM Van v LEFT JOIN FETCH v.assignedDriver d LEFT JOIN FETCH d.user ORDER BY v.registrationNumber")
    List<Van> findAllWithDriver();
}
