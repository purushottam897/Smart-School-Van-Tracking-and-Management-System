package com.schoolvan.tracking.service;

import com.schoolvan.tracking.dto.OperationsDtos.AttendanceMarkRequest;
import com.schoolvan.tracking.dto.OperationsDtos.AttendanceResponse;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final RideRepository rideRepository;
    private final DriverRepository driverRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            RideRepository rideRepository,
            DriverRepository driverRepository,
            StudentRouteRepository studentRouteRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.rideRepository = rideRepository;
        this.driverRepository = driverRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public AttendanceResponse markAttendance(Long actorUserId, Role actorRole, AttendanceMarkRequest req) {
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        Ride ride = null;
        if (req.rideId() != null) {
            ride = rideRepository.findByIdWithDetails(req.rideId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));
        }

        if (actorRole == Role.DRIVER) {
            Driver driver = driverRepository.findByUserId(actorUserId)
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Driver profile not found"));
            boolean assigned = studentRouteRepository.findActiveByStudentId(student.getId()).stream()
                    .anyMatch(sr -> sr.getRoute().getDriver() != null && sr.getRoute().getDriver().getId().equals(driver.getId()));
            if (!assigned) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You can only mark attendance for students assigned to your route.");
            }
        }

        LocalDate date = req.attendanceDate() == null ? LocalDate.now() : req.attendanceDate();
        Attendance att = attendanceRepository.findByStudentIdAndAttendanceDate(student.getId(), date)
                .orElseGet(() -> {
                    Attendance a = new Attendance();
                    a.setStudent(student);
                    a.setAttendanceDate(date);
                    return a;
                });

        PickupStatus prevPickup = att.getPickupStatus();
        if (ride != null) {
            att.setRide(ride);
        }
        if (req.schoolStatus() != null) {
            att.setSchoolStatus(req.schoolStatus());
        }
        if (req.pickupStatus() != null) {
            att.setPickupStatus(req.pickupStatus());
            if (req.pickupStatus() == PickupStatus.PICKED_UP && att.getPickedUpAt() == null) {
                att.setPickedUpAt(Instant.now());
            } else if (req.pickupStatus() == PickupStatus.DROPPED_OFF && att.getDroppedOffAt() == null) {
                att.setDroppedOffAt(Instant.now());
            }
        }
        att.setMarkedByUser(actor);
        att.setRemarks(req.remarks());
        att = attendanceRepository.save(att);

        if (req.pickupStatus() == PickupStatus.PICKED_UP && prevPickup != PickupStatus.PICKED_UP) {
            notificationService.notifyParentsOfStudent(
                    student, ride, NotificationType.STUDENT_PICKED_UP,
                    "Child Picked Up",
                    student.getFullName() + " has been marked as picked up by the school van.",
                    "picked-" + date
            );
        }
        return toResponse(att);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByDate(LocalDate date) {
        return attendanceRepository.findByDateWithDetails(date == null ? LocalDate.now() : date).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByStudent(Long studentId) {
        return attendanceRepository.findByStudentIdOrderByDateDesc(studentId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByRide(Long rideId) {
        return attendanceRepository.findByRideId(rideId).stream()
                .map(this::toResponse).toList();
    }

    public AttendanceResponse toResponse(Attendance a) {
        return new AttendanceResponse(
                a.getId(), a.getStudent().getId(), a.getStudent().getStudentCode(), a.getStudent().getFullName(),
                a.getStudent().getClassName(), a.getStudent().getSection(),
                a.getRide() == null ? null : a.getRide().getId(),
                a.getAttendanceDate(), a.getSchoolStatus(), a.getPickupStatus(),
                a.getPickedUpAt(), a.getDroppedOffAt(), a.getMarkedByUser().getFullName(), a.getRemarks()
        );
    }
}
