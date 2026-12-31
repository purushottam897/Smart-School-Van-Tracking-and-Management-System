package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.StopType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "route_stops", uniqueConstraints = {
        @UniqueConstraint(name = "uk_route_stop_order", columnNames = {"route_id", "stop_order"})
})
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(name = "stop_order", nullable = false)
    private int stopOrder;

    @Column(name = "stop_name", nullable = false, length = 150)
    private String stopName;

    @Enumerated(EnumType.STRING)
    @Column(name = "stop_type", nullable = false, columnDefinition = "ENUM('ORIGIN','PICKUP','DROPOFF','SCHOOL')")
    private StopType stopType = StopType.PICKUP;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "distance_from_prev_meters")
    private Integer distanceFromPrevMeters;

    @Column(name = "duration_from_prev_seconds")
    private Integer durationFromPrevSeconds;

    @Column(name = "planned_arrival_time")
    private LocalTime plannedArrivalTime;

    @Column(name = "geofence_radius_meters", nullable = false)
    private int geofenceRadiusMeters = 100;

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
    public Route getRoute() { return route; }
    public void setRoute(Route route) { this.route = route; }
    public int getStopOrder() { return stopOrder; }
    public void setStopOrder(int stopOrder) { this.stopOrder = stopOrder; }
    public String getStopName() { return stopName; }
    public void setStopName(String stopName) { this.stopName = stopName; }
    public StopType getStopType() { return stopType; }
    public void setStopType(StopType stopType) { this.stopType = stopType; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public Integer getDistanceFromPrevMeters() { return distanceFromPrevMeters; }
    public void setDistanceFromPrevMeters(Integer distanceFromPrevMeters) { this.distanceFromPrevMeters = distanceFromPrevMeters; }
    public Integer getDurationFromPrevSeconds() { return durationFromPrevSeconds; }
    public void setDurationFromPrevSeconds(Integer durationFromPrevSeconds) { this.durationFromPrevSeconds = durationFromPrevSeconds; }
    public LocalTime getPlannedArrivalTime() { return plannedArrivalTime; }
    public void setPlannedArrivalTime(LocalTime plannedArrivalTime) { this.plannedArrivalTime = plannedArrivalTime; }
    public int getGeofenceRadiusMeters() { return geofenceRadiusMeters; }
    public void setGeofenceRadiusMeters(int geofenceRadiusMeters) { this.geofenceRadiusMeters = geofenceRadiusMeters; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
