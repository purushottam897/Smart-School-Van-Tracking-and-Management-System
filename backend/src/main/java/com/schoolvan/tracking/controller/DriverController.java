package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.dto.RouteDtos.RouteResponse;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.RideService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/driver")
public class DriverController {

    private final RideService rideService;

    public DriverController(RideService rideService) {
        this.rideService = rideService;
    }

    @GetMapping("/dashboard")
    public DriverDashboardResponse dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return rideService.getDriverDashboard(principal.getUserId());
    }

    @GetMapping("/route")
    public RouteResponse route(@AuthenticationPrincipal UserPrincipal principal) {
        return rideService.getDriverDashboard(principal.getUserId()).assignedRoute();
    }

    @GetMapping("/students")
    public List<DriverStudentItem> students(@AuthenticationPrincipal UserPrincipal principal) {
        return rideService.getDriverStudents(principal.getUserId());
    }

    @GetMapping("/rides")
    public List<RideSummaryDto> rides(@AuthenticationPrincipal UserPrincipal principal) {
        return rideService.getDriverRides(principal.getUserId());
    }
}
