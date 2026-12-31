package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.OperationsDtos.AttendanceMarkRequest;
import com.schoolvan.tracking.dto.OperationsDtos.AttendanceResponse;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.AttendanceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    public AttendanceResponse mark(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AttendanceMarkRequest request
    ) {
        return attendanceService.markAttendance(principal.getUserId(), principal.getRole(), request);
    }

    @GetMapping("/ride/{rideId}")
    public List<AttendanceResponse> byRide(@PathVariable Long rideId) {
        return attendanceService.listByRide(rideId);
    }
}
