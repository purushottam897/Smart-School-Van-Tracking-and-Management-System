package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Enums.LinkStatus;
import com.schoolvan.tracking.entity.ParentStudent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParentStudentRepository extends JpaRepository<ParentStudent, Long> {
    Optional<ParentStudent> findByParentIdAndStudentId(Long parentId, Long studentId);
    boolean existsByParentIdAndStudentIdAndStatus(Long parentId, Long studentId, LinkStatus status);
    boolean existsByParentUserIdAndStudentIdAndStatus(Long userId, Long studentId, LinkStatus status);
    long countByStudentIdAndStatus(Long studentId, LinkStatus status);

    @Query("SELECT ps FROM ParentStudent ps JOIN FETCH ps.student WHERE ps.parent.id = :parentId AND ps.status = 'ACTIVE' ORDER BY ps.student.fullName")
    List<ParentStudent> findActiveByParentId(@Param("parentId") Long parentId);

    @Query("SELECT ps FROM ParentStudent ps JOIN FETCH ps.parent p JOIN FETCH p.user WHERE ps.student.id = :studentId AND ps.status = 'ACTIVE'")
    List<ParentStudent> findActiveByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT ps FROM ParentStudent ps JOIN FETCH ps.parent p JOIN FETCH p.user JOIN FETCH ps.student WHERE ps.status = 'ACTIVE'")
    List<ParentStudent> findAllActiveWithDetails();

    @Query("SELECT COUNT(ps) > 0 FROM ParentStudent ps JOIN StudentRoute sr ON sr.student.id = ps.student.id " +
           "WHERE ps.parent.user.id = :userId AND ps.status = 'ACTIVE' AND sr.active = true AND sr.route.id = :routeId")
    boolean isParentAuthorizedForRoute(@Param("userId") Long userId, @Param("routeId") Long routeId);
}
