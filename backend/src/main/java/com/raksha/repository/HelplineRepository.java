package com.raksha.repository;

import com.raksha.entity.Helpline;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HelplineRepository extends JpaRepository<Helpline, Long> {
    List<Helpline> findAllByOrderByPriorityOrderAsc();
    List<Helpline> findByCategoryIgnoreCaseOrderByPriorityOrderAsc(String category);
}
