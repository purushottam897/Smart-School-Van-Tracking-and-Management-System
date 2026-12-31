package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.Enums.Role;
import com.schoolvan.tracking.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByMobileNumber(String mobileNumber);
    Optional<User> findByEmailIgnoreCaseOrMobileNumber(String email, String mobileNumber);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByMobileNumber(String mobileNumber);
    boolean existsByRole(Role role);
    long countByRole(Role role);
}
