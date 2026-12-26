package com.raksha.repository;

import com.raksha.entity.LocationBreadcrumb;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LocationBreadcrumbRepository extends JpaRepository<LocationBreadcrumb, Long> {
    List<LocationBreadcrumb> findByAlertIdOrderByRecordedAtAsc(Long alertId);
    List<LocationBreadcrumb> findTop50ByUserIdOrderByRecordedAtDesc(Long userId);
    long countByUserId(Long userId);
}
