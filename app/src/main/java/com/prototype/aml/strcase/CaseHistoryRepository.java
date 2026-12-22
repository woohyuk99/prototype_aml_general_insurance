package com.prototype.aml.strcase;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseHistoryRepository extends JpaRepository<CaseHistoryEntity, Long> {
    List<CaseHistoryEntity> findByCaseIdOrderById(Long caseId);
}
