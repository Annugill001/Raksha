package com.raksha.repository;

import com.raksha.entity.SafetyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface SafetyReportRepository extends JpaRepository<SafetyReport, Long> {
    List<SafetyReport> findAllByOrderByCreatedAtDesc();
    List<SafetyReport> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserId(Long userId);
    long countByStatus(String status);
    long countByCategory(String category);
    long countByCreatedAtAfter(LocalDateTime after);
    List<SafetyReport> findByCreatedAtAfterOrderByCreatedAtAsc(LocalDateTime after);
}
