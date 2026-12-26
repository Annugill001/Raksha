package com.raksha.repository;

import com.raksha.entity.EmergencyContact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, Long> {
    List<EmergencyContact> findByUserIdOrderByIsPrimaryDescPriorityOrderAscCreatedAtAsc(Long userId);
    Optional<EmergencyContact> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
