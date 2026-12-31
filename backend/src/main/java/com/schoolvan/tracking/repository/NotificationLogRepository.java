package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {}
