package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Student;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByStudentCodeIgnoreCase(String studentCode);
    boolean existsByAdmissionNumber(String admissionNumber);
    long countByActiveTrue();
    List<Student> findAllByOrderByCreatedAtDesc();
}
