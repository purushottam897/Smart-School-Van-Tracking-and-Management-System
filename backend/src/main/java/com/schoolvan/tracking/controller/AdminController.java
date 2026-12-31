package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.AdminDtos.*;
import com.schoolvan.tracking.dto.AuthDtos.MessageResponse;
import com.schoolvan.tracking.dto.OperationsDtos.RideSummaryDto;
import com.schoolvan.tracking.repository.RideRepository;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.AdminService;
import com.schoolvan.tracking.service.RideService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final RideRepository rideRepository;
    private final RideService rideService;

    public AdminController(AdminService adminService, RideRepository rideRepository, RideService rideService) {
        this.adminService = adminService;
        this.rideRepository = rideRepository;
        this.rideService = rideService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return adminService.getDashboard();
    }

    // Drivers
    @PostMapping("/drivers")
    public DriverResponse createDriver(
            @Valid @RequestBody CreateDriverRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.createDriver(req, principal.getUserId(), AuthController.clientIp(http));
    }

    @GetMapping("/drivers")
    public List<DriverResponse> listDrivers() {
        return adminService.listDrivers();
    }

    @PutMapping("/drivers/{id}")
    public DriverResponse updateDriver(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDriverRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.updateDriver(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PatchMapping("/drivers/{id}/status")
    public DriverResponse toggleDriverStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusToggleRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.toggleDriverStatus(id, req.active(), principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/drivers/{id}/reset-password")
    public MessageResponse resetDriverPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetDriverPasswordRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        adminService.resetDriverPassword(id, req.newPassword(), principal.getUserId(), AuthController.clientIp(http));
        return new MessageResponse("Driver password reset successfully.");
    }

    @GetMapping("/drivers/{id}/rides")
    public List<RideSummaryDto> driverRideHistory(@PathVariable Long id) {
        return rideRepository.findByDriverIdOrderByCreatedAtDesc(id).stream()
                .map(rideService::toSummary).toList();
    }

    // Students
    @PostMapping("/students")
    public StudentResponse createStudent(
            @Valid @RequestBody CreateStudentRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.createStudent(req, principal.getUserId(), AuthController.clientIp(http));
    }

    @GetMapping("/students")
    public List<StudentResponse> listStudents() {
        return adminService.listStudents();
    }

    @PutMapping("/students/{id}")
    public StudentResponse updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStudentRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.updateStudent(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PostMapping("/students/{id}/geocode")
    public StudentResponse geocodeStudent(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.geocodeStudent(id, principal.getUserId(), AuthController.clientIp(http));
    }

    // Parents
    @GetMapping("/parents")
    public List<ParentResponse> listParents() {
        return adminService.listParents();
    }

    @PostMapping("/parents/link")
    public MessageResponse linkParent(
            @Valid @RequestBody ParentLinkChildRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        adminService.linkParentToStudent(req, principal.getUserId(), AuthController.clientIp(http));
        return new MessageResponse("Parent linked to student successfully.");
    }

    @DeleteMapping("/parents/links/{linkId}")
    public MessageResponse revokeLink(
            @PathVariable Long linkId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        adminService.revokeParentStudentLink(linkId, principal.getUserId(), AuthController.clientIp(http));
        return new MessageResponse("Parent-student link revoked.");
    }

    // Vans
    @GetMapping("/vans")
    public List<VanResponse> listVans() {
        return adminService.listVans();
    }

    @PostMapping("/vans")
    public VanResponse createVan(
            @Valid @RequestBody VanRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.createVan(req, principal.getUserId(), AuthController.clientIp(http));
    }

    @PutMapping("/vans/{id}")
    public VanResponse updateVan(
            @PathVariable Long id,
            @Valid @RequestBody VanRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return adminService.updateVan(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    // Audit Logs
    @GetMapping("/audit-logs")
    public List<AuditLogResponse> auditLogs() {
        return adminService.listAuditLogs();
    }
}
