package com.raksha.repository;

import com.raksha.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop100ByOrderByCreatedAtDesc();
    List<ActivityLog> findTop30ByUserIdOrderByCreatedAtDesc(Long userId);
}
