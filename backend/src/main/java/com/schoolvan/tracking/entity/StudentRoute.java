package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.RouteType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "student_route", uniqueConstraints = {
        @UniqueConstraint(name = "uk_student_route_assignment", columnNames = {"student_id", "route_id", "direction"})
})
public class StudentRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pickup_stop_id")
    private RouteStop pickupStop;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dropoff_stop_id")
    private RouteStop dropoffStop;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('MORNING_PICKUP','AFTERNOON_DROPOFF','BOTH')")
    private RouteType direction = RouteType.MORNING_PICKUP;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by_admin_id")
    private User assignedByAdmin;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt = Instant.now();

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Route getRoute() { return route; }
    public void setRoute(Route route) { this.route = route; }
    public RouteStop getPickupStop() { return pickupStop; }
    public void setPickupStop(RouteStop pickupStop) { this.pickupStop = pickupStop; }
    public RouteStop getDropoffStop() { return dropoffStop; }
    public void setDropoffStop(RouteStop dropoffStop) { this.dropoffStop = dropoffStop; }
    public RouteType getDirection() { return direction; }
    public void setDirection(RouteType direction) { this.direction = direction; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public User getAssignedByAdmin() { return assignedByAdmin; }
    public void setAssignedByAdmin(User assignedByAdmin) { this.assignedByAdmin = assignedByAdmin; }
    public Instant getAssignedAt() { return assignedAt; }
}
