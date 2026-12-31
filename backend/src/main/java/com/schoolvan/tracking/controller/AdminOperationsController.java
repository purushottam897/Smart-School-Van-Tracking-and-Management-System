package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.repository.RideRepository;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminOperationsController {

    private final AttendanceService attendanceService;
    private final RatingService ratingService;
    private final ReportService reportService;
    private final RideRepository rideRepository;
    private final RideService rideService;

    public AdminOperationsController(
            AttendanceService attendanceService,
            RatingService ratingService,
            ReportService reportService,
            RideRepository rideRepository,
            RideService rideService
    ) {
        this.attendanceService = attendanceService;
        this.ratingService = ratingService;
        this.reportService = reportService;
        this.rideRepository = rideRepository;
        this.rideService = rideService;
    }

    @GetMapping("/attendance")
    public List<AttendanceResponse> listAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return attendanceService.listByDate(date);
    }

    @PostMapping("/attendance")
    public AttendanceResponse markAttendance(
            @Valid @RequestBody AttendanceMarkRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return attendanceService.markAttendance(principal.getUserId(), principal.getRole(), req);
    }

    @GetMapping("/rides")
    public List<RideSummaryDto> listRides() {
        return rideRepository.findAllWithDetails().stream().map(rideService::toSummary).toList();
    }

    @GetMapping("/ratings")
    public List<DriverRatingResponse> listRatings() {
        return ratingService.listAllRatings();
    }

    @PatchMapping("/ratings/{id}/moderate")
    public DriverRatingResponse moderateRating(
            @PathVariable Long id,
            @Valid @RequestBody ModerateRatingRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest http
    ) {
        return ratingService.moderateRating(id, req, principal.getUserId(), AuthController.clientIp(http));
    }

    @GetMapping("/reports/drivers")
    public List<DriverReportRow> driverReport() {
        return reportService.driverReport();
    }

    @GetMapping("/reports/routes")
    public List<RouteReportRow> routeReport() {
        return reportService.routeReport();
    }

    @GetMapping("/reports/drivers/csv")
    public ResponseEntity<String> exportDriversCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"driver-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(reportService.exportDriverReportCsv());
    }
}
