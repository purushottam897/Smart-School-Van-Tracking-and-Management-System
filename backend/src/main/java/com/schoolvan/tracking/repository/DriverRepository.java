package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Driver;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    Optional<Driver> findByUserId(Long userId);
    boolean existsByLicenseNumber(String licenseNumber);
    long countByActiveTrue();

    @Query("SELECT d FROM Driver d JOIN FETCH d.user ORDER BY d.user.fullName")
    List<Driver> findAllWithUser();
}
