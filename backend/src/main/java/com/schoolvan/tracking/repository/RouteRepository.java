package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Route;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RouteRepository extends JpaRepository<Route, Long> {
    boolean existsByRouteCodeIgnoreCase(String routeCode);
    List<Route> findByDriverIdAndActiveTrue(Long driverId);
    long countByActiveTrue();

    @Query("SELECT r FROM Route r LEFT JOIN FETCH r.van LEFT JOIN FETCH r.driver d LEFT JOIN FETCH d.user ORDER BY r.createdAt DESC")
    List<Route> findAllWithAssignments();
}
