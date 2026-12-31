package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.AuthDtos.MessageResponse;
import com.schoolvan.tracking.dto.RouteDtos.*;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.RouteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/routes")
public class AdminRouteController {

    private final RouteService routeService;

    public AdminRouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping
    public List<RouteResponse> list() {
        return routeService.listRoutes();
    }

    @GetMapping("/{id}")
    public RouteResponse get(@PathVariable Long id) {
        return routeService.getRoute(id);
    }

    @PostMapping
    public RouteResponse create(
            @Valid @RequestBody CreateRouteRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.createRoute(req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/{id}/stops")
    public RouteResponse addStop(
            @PathVariable Long id,
            @Valid @RequestBody RouteStopRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.addStop(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @DeleteMapping("/{id}/stops/{stopId}")
    public RouteResponse deleteStop(
            @PathVariable Long id,
            @PathVariable Long stopId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.deleteStop(id, stopId, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/{id}/students")
    public RouteResponse assignStudents(
            @PathVariable Long id,
            @Valid @RequestBody AssignStudentsRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.assignStudents(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/optimize")
    public RouteResponse optimize(
            @Valid @RequestBody OptimizeRouteRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.optimizeRoute(req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/{id}/approve")
    public RouteResponse approve(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.approveRoute(id, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/{id}/assign")
    public RouteResponse assign(
            @PathVariable Long id,
            @Valid @RequestBody AssignRouteResourcesRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return routeService.assignResources(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/{id}/delay-alert")
    public MessageResponse delayAlert(
            @PathVariable Long id,
            @Valid @RequestBody DelayAlertRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        routeService.sendDelayAlert(id, req.message(), principal.getUserId(), AuthController.clientIp(http));
        return new MessageResponse("Delay alert sent to linked parents on this route.");
    }
}
