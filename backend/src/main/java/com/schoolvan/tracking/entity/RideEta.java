package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.EtaSource;
import com.schoolvan.tracking.entity.Enums.StopStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ride_eta", uniqueConstraints = {
        @UniqueConstraint(name = "uk_ride_eta_stop", columnNames = {"ride_id", "route_stop_id"})
})
public class RideEta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ride_id", nullable = false)
    private Ride ride;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_stop_id", nullable = false)
    private RouteStop routeStop;

    @Column(name = "remaining_distance_meters", nullable = false)
    private int remainingDistanceMeters;

    @Column(name = "estimated_duration_seconds", nullable = false)
    private int estimatedDurationSeconds;

    @Column(name = "estimated_arrival_at", nullable = false)
    private Instant estimatedArrivalAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('GOOGLE_ROUTES_TRAFFIC','GOOGLE_DIRECTIONS','HAVERSINE_FALLBACK')")
    private EtaSource source;

    @Column(name = "traffic_delay_seconds")
    private Integer trafficDelaySeconds;

    @Enumerated(EnumType.STRING)
    @Column(name = "stop_status", nullable = false, columnDefinition = "ENUM('UPCOMING','APPROACHING','ARRIVED','DEPARTED','SKIPPED')")
    private StopStatus stopStatus = StopStatus.UPCOMING;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt = Instant.now();

    public Long getId() { return id; }
    public Ride getRide() { return ride; }
    public void setRide(Ride ride) { this.ride = ride; }
    public RouteStop getRouteStop() { return routeStop; }
    public void setRouteStop(RouteStop routeStop) { this.routeStop = routeStop; }
    public int getRemainingDistanceMeters() { return remainingDistanceMeters; }
    public void setRemainingDistanceMeters(int remainingDistanceMeters) { this.remainingDistanceMeters = remainingDistanceMeters; }
    public int getEstimatedDurationSeconds() { return estimatedDurationSeconds; }
    public void setEstimatedDurationSeconds(int estimatedDurationSeconds) { this.estimatedDurationSeconds = estimatedDurationSeconds; }
    public Instant getEstimatedArrivalAt() { return estimatedArrivalAt; }
    public void setEstimatedArrivalAt(Instant estimatedArrivalAt) { this.estimatedArrivalAt = estimatedArrivalAt; }
    public EtaSource getSource() { return source; }
    public void setSource(EtaSource source) { this.source = source; }
    public Integer getTrafficDelaySeconds() { return trafficDelaySeconds; }
    public void setTrafficDelaySeconds(Integer trafficDelaySeconds) { this.trafficDelaySeconds = trafficDelaySeconds; }
    public StopStatus getStopStatus() { return stopStatus; }
    public void setStopStatus(StopStatus stopStatus) { this.stopStatus = stopStatus; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}
