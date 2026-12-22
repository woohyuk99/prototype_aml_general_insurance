package com.prototype.aml.core.cdd;

public enum CddTiming {
    EXEMPT("고객확인 면제 대상"),
    BEFORE_CONTRACT("계약 체결 전에 고객확인"),
    AT_PAYOUT("지급할 때 수익자 확인");

    private final String label;

    CddTiming(String label) { this.label = label; }

    public String label() { return label; }
}
