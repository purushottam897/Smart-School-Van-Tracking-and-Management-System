package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.ApprovalStatus;
import com.schoolvan.tracking.entity.Enums.RouteType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_code", nullable = false, unique = true, length = 40)
    private String routeCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "route_type", nullable = false, columnDefinition = "ENUM('MORNING_PICKUP','AFTERNOON_DROPOFF','BOTH')")
    private RouteType routeType = RouteType.MORNING_PICKUP;

    @Column(name = "origin_label", nullable = false, length = 200)
    private String originLabel;

    @Column(name = "origin_address", nullable = false, length = 500)
    private String originAddress;

    @Column(name = "origin_lat", precision = 10, scale = 7)
    private BigDecimal originLat;

    @Column(name = "origin_lng", precision = 10, scale = 7)
    private BigDecimal originLng;

    @Column(name = "destination_label", nullable = false, length = 200)
    private String destinationLabel;

    @Column(name = "destination_address", nullable = false, length = 500)
    private String destinationAddress;

    @Column(name = "destination_lat", precision = 10, scale = 7)
    private BigDecimal destinationLat;

    @Column(name = "destination_lng", precision = 10, scale = 7)
    private BigDecimal destinationLng;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "van_id")
    private Van van;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, columnDefinition = "ENUM('DRAFT','OPTIMIZED_PENDING_APPROVAL','APPROVED','ARCHIVED')")
    private ApprovalStatus approvalStatus = ApprovalStatus.DRAFT;

    @Column(name = "total_distance_meters")
    private Integer totalDistanceMeters;

    @Column(name = "estimated_duration_seconds")
    private Integer estimatedDurationSeconds;

    @Column(name = "encoded_polyline", columnDefinition = "MEDIUMTEXT")
    private String encodedPolyline;

    @Column(name = "traffic_aware", nullable = false)
    private boolean trafficAware = true;

    @Column(name = "optimized_at")
    private Instant optimizedAt;

    @Column(name = "optimization_notes", length = 500)
    private String optimizationNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_admin_id")
    private User approvedByAdmin;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "scheduled_start_time")
    private LocalTime scheduledStartTime;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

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
    public String getRouteCode() { return routeCode; }
    public void setRouteCode(String routeCode) { this.routeCode = routeCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public RouteType getRouteType() { return routeType; }
    public void setRouteType(RouteType routeType) { this.routeType = routeType; }
    public String getOriginLabel() { return originLabel; }
    public void setOriginLabel(String originLabel) { this.originLabel = originLabel; }
    public String getOriginAddress() { return originAddress; }
    public void setOriginAddress(String originAddress) { this.originAddress = originAddress; }
    public BigDecimal getOriginLat() { return originLat; }
    public void setOriginLat(BigDecimal originLat) { this.originLat = originLat; }
    public BigDecimal getOriginLng() { return originLng; }
    public void setOriginLng(BigDecimal originLng) { this.originLng = originLng; }
    public String getDestinationLabel() { return destinationLabel; }
    public void setDestinationLabel(String destinationLabel) { this.destinationLabel = destinationLabel; }
    public String getDestinationAddress() { return destinationAddress; }
    public void setDestinationAddress(String destinationAddress) { this.destinationAddress = destinationAddress; }
    public BigDecimal getDestinationLat() { return destinationLat; }
    public void setDestinationLat(BigDecimal destinationLat) { this.destinationLat = destinationLat; }
    public BigDecimal getDestinationLng() { return destinationLng; }
    public void setDestinationLng(BigDecimal destinationLng) { this.destinationLng = destinationLng; }
    public Van getVan() { return van; }
    public void setVan(Van van) { this.van = van; }
    public Driver getDriver() { return driver; }
    public void setDriver(Driver driver) { this.driver = driver; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public Integer getTotalDistanceMeters() { return totalDistanceMeters; }
    public void setTotalDistanceMeters(Integer totalDistanceMeters) { this.totalDistanceMeters = totalDistanceMeters; }
    public Integer getEstimatedDurationSeconds() { return estimatedDurationSeconds; }
    public void setEstimatedDurationSeconds(Integer estimatedDurationSeconds) { this.estimatedDurationSeconds = estimatedDurationSeconds; }
    public String getEncodedPolyline() { return encodedPolyline; }
    public void setEncodedPolyline(String encodedPolyline) { this.encodedPolyline = encodedPolyline; }
    public boolean isTrafficAware() { return trafficAware; }
    public void setTrafficAware(boolean trafficAware) { this.trafficAware = trafficAware; }
    public Instant getOptimizedAt() { return optimizedAt; }
    public void setOptimizedAt(Instant optimizedAt) { this.optimizedAt = optimizedAt; }
    public String getOptimizationNotes() { return optimizationNotes; }
    public void setOptimizationNotes(String optimizationNotes) { this.optimizationNotes = optimizationNotes; }
    public User getApprovedByAdmin() { return approvedByAdmin; }
    public void setApprovedByAdmin(User approvedByAdmin) { this.approvedByAdmin = approvedByAdmin; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public LocalTime getScheduledStartTime() { return scheduledStartTime; }
    public void setScheduledStartTime(LocalTime scheduledStartTime) { this.scheduledStartTime = scheduledStartTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
