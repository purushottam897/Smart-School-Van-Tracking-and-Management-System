package com.schoolvan.tracking.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "student_code_sequences")
@IdClass(StudentCodeSequence.SequenceId.class)
public class StudentCodeSequence {

    @Id
    @Column(nullable = false, length = 16)
    private String prefix;

    @Id
    @Column(name = "academic_year", nullable = false)
    private int academicYear;

    @Column(name = "next_seq", nullable = false)
    private int nextSeq = 1;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public StudentCodeSequence() {}

    public StudentCodeSequence(String prefix, int academicYear, int nextSeq) {
        this.prefix = prefix;
        this.academicYear = academicYear;
        this.nextSeq = nextSeq;
    }

    public String getPrefix() { return prefix; }
    public int getAcademicYear() { return academicYear; }
    public int getNextSeq() { return nextSeq; }
    public void setNextSeq(int nextSeq) { this.nextSeq = nextSeq; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static class SequenceId implements Serializable {
        private String prefix;
        private int academicYear;

        public SequenceId() {}

        public SequenceId(String prefix, int academicYear) {
            this.prefix = prefix;
            this.academicYear = academicYear;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SequenceId that)) return false;
            return academicYear == that.academicYear && Objects.equals(prefix, that.prefix);
        }

        @Override
        public int hashCode() {
            return Objects.hash(prefix, academicYear);
        }
    }
}
