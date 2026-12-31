package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.StudentCodeSequence;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentCodeSequenceRepository extends JpaRepository<StudentCodeSequence, StudentCodeSequence.SequenceId> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM StudentCodeSequence s WHERE s.prefix = :prefix AND s.academicYear = :year")
    Optional<StudentCodeSequence> findForUpdate(@Param("prefix") String prefix, @Param("year") int year);
}
