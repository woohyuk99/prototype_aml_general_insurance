package com.prototype.aml.core.workflow;

import java.util.EnumSet;
import java.util.Set;

public enum CaseStatus {
    NEW("신규"), INVESTIGATING("조사 중"), WAITING_APPROVAL("결재 대기"), REPORT_DECIDED("보고 결정"),
    REPORTED("보고 완료"), EXCLUDED("보고 제외");

    public static final Set<CaseStatus> OPEN = EnumSet.of(NEW, INVESTIGATING, WAITING_APPROVAL, REPORT_DECIDED);

    private final String label;

    CaseStatus(String label) { this.label = label; }

    public String label() { return label; }

    public boolean isOpen() { return OPEN.contains(this); }
}
