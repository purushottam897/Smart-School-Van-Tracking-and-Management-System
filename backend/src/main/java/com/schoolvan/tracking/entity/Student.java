package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.GeocodeStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_code", nullable = false, unique = true, length = 30)
    private String studentCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "class_name", nullable = false, length = 30)
    private String className;

    @Column(nullable = false, length = 20)
    private String section;

    @Column(name = "admission_number", unique = true, length = 60)
    private String admissionNumber;

    @Column(name = "admission_date")
    private LocalDate admissionDate;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "pickup_address", nullable = false, length = 500)
    private String pickupAddress;

    @Column(name = "pickup_lat", precision = 10, scale = 7)
    private BigDecimal pickupLat;

    @Column(name = "pickup_lng", precision = 10, scale = 7)
    private BigDecimal pickupLng;

    @Column(name = "dropoff_address", nullable = false, length = 500)
    private String dropoffAddress;

    @Column(name = "dropoff_lat", precision = 10, scale = 7)
    private BigDecimal dropoffLat;

    @Column(name = "dropoff_lng", precision = 10, scale = 7)
    private BigDecimal dropoffLng;

    @Enumerated(EnumType.STRING)
    @Column(name = "geocode_status", nullable = false, columnDefinition = "ENUM('PENDING','GEOCODED','FAILED')")
    private GeocodeStatus geocodeStatus = GeocodeStatus.PENDING;

    @Column(name = "expected_parent_name", length = 150)
    private String expectedParentName;

    @Column(name = "expected_parent_email", length = 190)
    private String expectedParentEmail;

    @Column(name = "expected_parent_mobile", length = 20)
    private String expectedParentMobile;

    @Column(name = "secondary_parent_email", length = 190)
    private String secondaryParentEmail;

    @Column(name = "secondary_parent_mobile", length = 20)
    private String secondaryParentMobile;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_admin_id")
    private User createdByAdmin;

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
    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getAdmissionNumber() { return admissionNumber; }
    public void setAdmissionNumber(String admissionNumber) { this.admissionNumber = admissionNumber; }
    public LocalDate getAdmissionDate() { return admissionDate; }
    public void setAdmissionDate(LocalDate admissionDate) { this.admissionDate = admissionDate; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
    public BigDecimal getPickupLat() { return pickupLat; }
    public void setPickupLat(BigDecimal pickupLat) { this.pickupLat = pickupLat; }
    public BigDecimal getPickupLng() { return pickupLng; }
    public void setPickupLng(BigDecimal pickupLng) { this.pickupLng = pickupLng; }
    public String getDropoffAddress() { return dropoffAddress; }
    public void setDropoffAddress(String dropoffAddress) { this.dropoffAddress = dropoffAddress; }
    public BigDecimal getDropoffLat() { return dropoffLat; }
    public void setDropoffLat(BigDecimal dropoffLat) { this.dropoffLat = dropoffLat; }
    public BigDecimal getDropoffLng() { return dropoffLng; }
    public void setDropoffLng(BigDecimal dropoffLng) { this.dropoffLng = dropoffLng; }
    public GeocodeStatus getGeocodeStatus() { return geocodeStatus; }
    public void setGeocodeStatus(GeocodeStatus geocodeStatus) { this.geocodeStatus = geocodeStatus; }
    public String getExpectedParentName() { return expectedParentName; }
    public void setExpectedParentName(String expectedParentName) { this.expectedParentName = expectedParentName; }
    public String getExpectedParentEmail() { return expectedParentEmail; }
    public void setExpectedParentEmail(String expectedParentEmail) { this.expectedParentEmail = expectedParentEmail; }
    public String getExpectedParentMobile() { return expectedParentMobile; }
    public void setExpectedParentMobile(String expectedParentMobile) { this.expectedParentMobile = expectedParentMobile; }
    public String getSecondaryParentEmail() { return secondaryParentEmail; }
    public void setSecondaryParentEmail(String secondaryParentEmail) { this.secondaryParentEmail = secondaryParentEmail; }
    public String getSecondaryParentMobile() { return secondaryParentMobile; }
    public void setSecondaryParentMobile(String secondaryParentMobile) { this.secondaryParentMobile = secondaryParentMobile; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public User getCreatedByAdmin() { return createdByAdmin; }
    public void setCreatedByAdmin(User createdByAdmin) { this.createdByAdmin = createdByAdmin; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
