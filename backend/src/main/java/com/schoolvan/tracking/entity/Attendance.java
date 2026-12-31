package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.PickupStatus;
import com.schoolvan.tracking.entity.Enums.SchoolAttendanceStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "attendance", uniqueConstraints = {
        @UniqueConstraint(name = "uk_attendance_student_date", columnNames = {"student_id", "attendance_date"})
})
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ride_id")
    private Ride ride;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "school_status", nullable = false, columnDefinition = "ENUM('PRESENT','ABSENT','UNMARKED','EXCUSED')")
    private SchoolAttendanceStatus schoolStatus = SchoolAttendanceStatus.UNMARKED;

    @Enumerated(EnumType.STRING)
    @Column(name = "pickup_status", nullable = false, columnDefinition = "ENUM('WAITING','PICKED_UP','DROPPED_OFF','ABSENT_SKIPPED','NOT_APPLICABLE')")
    private PickupStatus pickupStatus = PickupStatus.WAITING;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "dropped_off_at")
    private Instant droppedOffAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marked_by_user_id", nullable = false)
    private User markedByUser;

    @Column(length = 300)
    private String remarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Ride getRide() { return ride; }
    public void setRide(Ride ride) { this.ride = ride; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public SchoolAttendanceStatus getSchoolStatus() { return schoolStatus; }
    public void setSchoolStatus(SchoolAttendanceStatus schoolStatus) { this.schoolStatus = schoolStatus; }
    public PickupStatus getPickupStatus() { return pickupStatus; }
    public void setPickupStatus(PickupStatus pickupStatus) { this.pickupStatus = pickupStatus; }
    public Instant getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(Instant pickedUpAt) { this.pickedUpAt = pickedUpAt; }
    public Instant getDroppedOffAt() { return droppedOffAt; }
    public void setDroppedOffAt(Instant droppedOffAt) { this.droppedOffAt = droppedOffAt; }
    public User getMarkedByUser() { return markedByUser; }
    public void setMarkedByUser(User markedByUser) { this.markedByUser = markedByUser; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
