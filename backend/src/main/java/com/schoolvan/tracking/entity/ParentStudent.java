package com.schoolvan.tracking.entity;

import com.schoolvan.tracking.entity.Enums.LinkStatus;
import com.schoolvan.tracking.entity.Enums.LinkedVia;
import com.schoolvan.tracking.entity.Enums.RelationshipType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "parent_student", uniqueConstraints = {
        @UniqueConstraint(name = "uk_parent_student", columnNames = {"parent_id", "student_id"})
})
public class ParentStudent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_id", nullable = false)
    private Parent parent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship_type", nullable = false, columnDefinition = "ENUM('FATHER','MOTHER','GUARDIAN','OTHER')")
    private RelationshipType relationshipType = RelationshipType.GUARDIAN;

    @Column(name = "is_primary", nullable = false)
    private boolean primary = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('ACTIVE','REVOKED')")
    private LinkStatus status = LinkStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "linked_via", nullable = false, columnDefinition = "ENUM('OTP_VERIFICATION','ADMIN_LINKED')")
    private LinkedVia linkedVia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_by_admin_id")
    private User linkedByAdmin;

    @Column(name = "linked_at", nullable = false, updatable = false)
    private Instant linkedAt = Instant.now();

    @Column(name = "revoked_at")
    private Instant revokedAt;

    public Long getId() { return id; }
    public Parent getParent() { return parent; }
    public void setParent(Parent parent) { this.parent = parent; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public RelationshipType getRelationshipType() { return relationshipType; }
    public void setRelationshipType(RelationshipType relationshipType) { this.relationshipType = relationshipType; }
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; }
    public LinkStatus getStatus() { return status; }
    public void setStatus(LinkStatus status) { this.status = status; }
    public LinkedVia getLinkedVia() { return linkedVia; }
    public void setLinkedVia(LinkedVia linkedVia) { this.linkedVia = linkedVia; }
    public User getLinkedByAdmin() { return linkedByAdmin; }
    public void setLinkedByAdmin(User linkedByAdmin) { this.linkedByAdmin = linkedByAdmin; }
    public Instant getLinkedAt() { return linkedAt; }
    public void setLinkedAt(Instant linkedAt) { this.linkedAt = linkedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
}
