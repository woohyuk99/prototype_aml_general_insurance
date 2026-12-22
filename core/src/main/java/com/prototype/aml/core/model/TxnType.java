package com.prototype.aml.core.model;

public enum TxnType {
    PREMIUM("보험료 납입", false),
    CLAIM("보험금 지급", true),
    SURRENDER("해지환급금 지급", true),
    REFUND("과오납 환급", true),
    PARTY_CHANGE("계약자·수익자 변경", false);

    private final String label;
    private final boolean payout;

    TxnType(String label, boolean payout) {
        this.label = label;
        this.payout = payout;
    }

    public String label() { return label; }

    /** 보험사에서 돈이 나가는 거래인가 */
    public boolean isPayout() { return payout; }
}
