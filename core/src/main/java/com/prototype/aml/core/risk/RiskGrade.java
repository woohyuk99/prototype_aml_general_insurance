package com.prototype.aml.core.risk;

public enum RiskGrade {
    LOW(3), MEDIUM(2), HIGH(1);

    private final int cddCycleYears;

    RiskGrade(int cddCycleYears) { this.cddCycleYears = cddCycleYears; }

    /** 고객확인 재이행 주기(년). 법정값이 아니라 회사가 정하는 값이다. */
    public int cddCycleYears() { return cddCycleYears; }

    public static RiskGrade of(int score) { return score >= 70 ? HIGH : score >= 40 ? MEDIUM : LOW; }
}
