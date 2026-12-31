package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Attendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByStudentIdAndAttendanceDate(Long studentId, LocalDate attendanceDate);

    @Query("SELECT a FROM Attendance a JOIN FETCH a.student JOIN FETCH a.markedByUser WHERE a.attendanceDate = :date ORDER BY a.student.fullName")
    List<Attendance> findByDateWithDetails(@Param("date") LocalDate date);

    @Query("SELECT a FROM Attendance a JOIN FETCH a.student JOIN FETCH a.markedByUser WHERE a.student.id = :studentId ORDER BY a.attendanceDate DESC")
    List<Attendance> findByStudentIdOrderByDateDesc(@Param("studentId") Long studentId);

    @Query("SELECT a FROM Attendance a JOIN FETCH a.student WHERE a.ride.id = :rideId ORDER BY a.student.fullName")
    List<Attendance> findByRideId(@Param("rideId") Long rideId);
}
