package com.prototype.aml.ctr;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CtrReportRepository extends JpaRepository<CtrReportEntity, Long> {
    List<CtrReportEntity> findByTradeOnBetween(LocalDate from, LocalDate to);
}
