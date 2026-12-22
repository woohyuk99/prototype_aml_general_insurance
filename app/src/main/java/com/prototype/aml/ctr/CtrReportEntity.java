package com.prototype.aml.ctr;

import com.prototype.aml.core.ctr.CashDirection;
import com.prototype.aml.core.ctr.CtrLine;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** 보고 기록. 보고한 뒤 합계가 바뀌면 새 행으로 다시 남긴다. */
@Entity
@Table(name = "ctr_report")
public class CtrReportEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long customerId;
    private LocalDate tradeOn;
    @Enumerated(EnumType.STRING)
    private CashDirection direction;
    private long total;
    private String reportedBy;
    private Instant reportedAt;

    protected CtrReportEntity() { }

    public CtrReportEntity(CtrLine line, String actor, Instant now) {
        this.customerId = line.customerId();
        this.tradeOn = line.tradeOn();
        this.direction = line.direction();
        this.total = line.total();
        this.reportedBy = actor;
        this.reportedAt = now;
    }

    public boolean covers(CtrLine line) {
        return sameGroup(line) && total == line.total();
    }

    public boolean sameGroup(CtrLine line) {
        return customerId == line.customerId() && tradeOn.equals(line.tradeOn()) && direction == line.direction();
    }
}
