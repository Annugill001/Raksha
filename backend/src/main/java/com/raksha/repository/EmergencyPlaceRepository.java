package com.raksha.repository;

import com.raksha.entity.EmergencyPlace;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmergencyPlaceRepository extends JpaRepository<EmergencyPlace, Long> {
    List<EmergencyPlace> findByTypeIgnoreCase(String type);
    List<EmergencyPlace> findByCityIgnoreCase(String city);
    List<EmergencyPlace> findAllByOrderByCityAscTypeAscNameAsc();
    long countByType(String type);
}
