package com.prototype.aml.strcase;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 추가만 하는 처리 이력. 운영 DB에서는 트리거가 수정과 삭제를 막는다. */
@Entity
@Table(name = "aml_case_history")
public class CaseHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long caseId;
    private String actor;
    private String action;
    private String detail;
    private Instant createdAt;

    protected CaseHistoryEntity() { }

    public CaseHistoryEntity(long caseId, String actor, String action, String detail, Instant now) {
        this.caseId = caseId;
        this.actor = actor;
        this.action = action;
        this.detail = detail;
        this.createdAt = now;
    }

    public String getActor() { return actor; }

    public String getAction() { return action; }

    public String getDetail() { return detail; }

    public Instant getCreatedAt() { return createdAt; }
}
