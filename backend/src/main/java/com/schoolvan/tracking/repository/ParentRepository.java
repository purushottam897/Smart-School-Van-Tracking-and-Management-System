package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Parent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ParentRepository extends JpaRepository<Parent, Long> {
    Optional<Parent> findByUserId(Long userId);
    long countByVerifiedTrue();

    @Query("SELECT p FROM Parent p JOIN FETCH p.user ORDER BY p.user.fullName")
    List<Parent> findAllWithUser();
}
