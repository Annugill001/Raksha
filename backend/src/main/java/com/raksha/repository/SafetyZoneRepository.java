package com.raksha.repository;

import com.raksha.entity.SafetyZone;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SafetyZoneRepository extends JpaRepository<SafetyZone, Long> {
    List<SafetyZone> findByCityIgnoreCase(String city);
    List<SafetyZone> findAllByOrderBySafetyScoreAsc();
}
