package com.tumorinsight.ai.repository;

import com.tumorinsight.ai.entity.AnalysisRecord;
import com.tumorinsight.ai.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnalysisRecordRepository extends JpaRepository<AnalysisRecord, Long> {

    Page<AnalysisRecord> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    long countByUser(User user);
}
