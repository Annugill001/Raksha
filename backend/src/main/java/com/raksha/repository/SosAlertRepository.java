package com.raksha.repository;

import com.raksha.entity.SosAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SosAlertRepository extends JpaRepository<SosAlert, Long> {
    List<SosAlert> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<SosAlert> findAllByOrderByCreatedAtDesc();
    Optional<SosAlert> findByAlertCode(String alertCode);
    long countByStatus(String status);
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, String status);
    long countByCreatedAtAfter(LocalDateTime after);
    List<SosAlert> findByCreatedAtAfterOrderByCreatedAtAsc(LocalDateTime after);
}
