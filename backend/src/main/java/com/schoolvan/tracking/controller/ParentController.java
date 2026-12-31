package com.schoolvan.tracking.controller;

import com.schoolvan.tracking.dto.AuthDtos.MessageResponse;
import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.security.UserPrincipal;
import com.schoolvan.tracking.service.NotificationService;
import com.schoolvan.tracking.service.ParentService;
import com.schoolvan.tracking.service.RatingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parent")
public class ParentController {

    private final ParentService parentService;
    private final NotificationService notificationService;
    private final RatingService ratingService;

    public ParentController(
            ParentService parentService,
            NotificationService notificationService,
            RatingService ratingService
    ) {
        this.parentService = parentService;
        this.notificationService = notificationService;
        this.ratingService = ratingService;
    }

    @GetMapping("/dashboard")
    public ParentDashboardResponse dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return parentService.getDashboard(principal.getUserId());
    }

    @GetMapping("/children")
    public List<ParentChildSummary> children(@AuthenticationPrincipal UserPrincipal principal) {
        return parentService.getChildren(principal.getUserId());
    }

    @GetMapping("/children/{id}/tracking")
    public ParentTrackingResponse tracking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return parentService.getChildTracking(principal.getUserId(), id);
    }

    @GetMapping("/children/{id}/attendance")
    public List<AttendanceResponse> attendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return parentService.getChildAttendance(principal.getUserId(), id);
    }

    @GetMapping("/children/{id}/rides")
    public List<RideSummaryDto> rides(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return parentService.getChildRides(principal.getUserId(), id);
    }

    @GetMapping("/children/{id}/driver")
    public ParentDriverProfile driver(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return parentService.getChildDriver(principal.getUserId(), id);
    }

    @PostMapping("/children/link-request")
    public MessageResponse linkChild(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ParentAddChildRequest req,
            HttpServletRequest http
    ) {
        return parentService.requestAdditionalChildLink(principal.getUserId(), req, AuthController.clientIp(http));
    }

    @GetMapping("/notifications")
    public List<NotificationDto> notifications(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationService.getForUser(principal.getUserId());
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationDto markRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return notificationService.markRead(principal.getUserId(), id);
    }

    @PostMapping("/notifications/read-all")
    public MessageResponse markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        int updated = notificationService.markAllRead(principal.getUserId());
        return new MessageResponse("Marked " + updated + " notification(s) as read.");
    }

    @PostMapping("/fcm-token")
    public MessageResponse saveFcmToken(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody FcmTokenRequest req
    ) {
        return parentService.saveFcmToken(principal.getUserId(), req);
    }

    @PostMapping("/ratings")
    public DriverRatingResponse submitRating(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubmitRatingRequest req
    ) {
        return ratingService.submitParentRating(principal.getUserId(), req);
    }
}
