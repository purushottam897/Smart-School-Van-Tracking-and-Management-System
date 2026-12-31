package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Enums.RouteType;
import com.schoolvan.tracking.entity.StudentRoute;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRouteRepository extends JpaRepository<StudentRoute, Long> {
    Optional<StudentRoute> findByStudentIdAndRouteIdAndDirection(Long studentId, Long routeId, RouteType direction);
    long countByRouteIdAndActiveTrue(Long routeId);

    @Query("SELECT sr FROM StudentRoute sr JOIN FETCH sr.student LEFT JOIN FETCH sr.pickupStop LEFT JOIN FETCH sr.dropoffStop " +
           "WHERE sr.route.id = :routeId AND sr.active = true ORDER BY sr.student.fullName")
    List<StudentRoute> findActiveByRouteId(@Param("routeId") Long routeId);

    @Query("SELECT sr FROM StudentRoute sr JOIN FETCH sr.route r LEFT JOIN FETCH r.van LEFT JOIN FETCH r.driver d LEFT JOIN FETCH d.user " +
           "LEFT JOIN FETCH sr.pickupStop LEFT JOIN FETCH sr.dropoffStop " +
           "WHERE sr.student.id = :studentId AND sr.active = true")
    List<StudentRoute> findActiveByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT sr FROM StudentRoute sr JOIN FETCH sr.student JOIN FETCH sr.route WHERE sr.active = true")
    List<StudentRoute> findAllActive();
}
