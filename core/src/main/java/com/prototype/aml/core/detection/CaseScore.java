package com.prototype.aml.core.detection;

public final class CaseScore {
    private CaseScore() { }

    /** 건의 위험점수. 금액, 관계 미확인 상대방, 명단 일치, 고객 위험점수를 더한다. */
    public static int of(Rule rule, long amount, boolean hasUnverifiedParty, int customerScore) {
        double score = 35 + Math.min(25, amount / 15_000_000d) + (hasUnverifiedParty ? 20 : 0)
                + (rule == Rule.R09 ? 15 : 0) + customerScore * 0.2;
        return (int) Math.min(99, Math.round(score));
    }
}
