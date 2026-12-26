package com.raksha.repository;

import com.raksha.entity.SafeWalkSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SafeWalkSessionRepository extends JpaRepository<SafeWalkSession, Long> {
    List<SafeWalkSession> findByUserIdOrderByStartedAtDesc(Long userId);
    Optional<SafeWalkSession> findFirstByUserIdAndStatusOrderByStartedAtDesc(Long userId, String status);
    List<SafeWalkSession> findByStatusAndCheckInDeadlineBefore(String status, LocalDateTime cutoff);
    long countByUserId(Long userId);
    long countByStatus(String status);
}
