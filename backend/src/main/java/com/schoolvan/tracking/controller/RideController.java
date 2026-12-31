package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.RideService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @PostMapping("/start")
    public RideSummaryDto start(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) StartRideRequest request
    ) {
        return rideService.startRide(principal.getUserId(), request);
    }

    @PostMapping("/end")
    public RideSummaryDto end(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody EndRideRequest request
    ) {
        return rideService.endRide(principal.getUserId(), request);
    }

    @PostMapping("/location")
    public LiveTrackingEvent location(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LocationUpdateRequest request
    ) {
        return rideService.recordLocation(principal.getUserId(), request);
    }

    @PostMapping("/{id}/school-arrived")
    public RideSummaryDto schoolArrived(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return rideService.markSchoolArrived(principal.getUserId(), id);
    }

    @GetMapping("/{id}/summary")
    public RideSummaryDto summary(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return rideService.getAuthorizedRideSummary(principal.getUserId(), principal.getRole(), id);
    }
}
