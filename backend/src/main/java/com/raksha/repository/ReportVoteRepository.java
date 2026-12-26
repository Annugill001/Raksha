package com.raksha.repository;

import com.raksha.entity.ReportVote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReportVoteRepository extends JpaRepository<ReportVote, Long> {
    Optional<ReportVote> findByReportIdAndUserId(Long reportId, Long userId);
    List<ReportVote> findByUserId(Long userId);
    void deleteByReportId(Long reportId);
}
