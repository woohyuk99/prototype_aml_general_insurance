package com.prototype.aml.core.model;

/** 상품별 위험점수. 회사의 상품 위험평가 결과로 바꿔 쓴다. */
public enum Product {
    LONG_TERM_SAVINGS("장기저축성보험", 85),
    LONG_TERM_PROPERTY("장기재물종합보험", 60),
    LONG_TERM_PROTECTION("장기보장성보험", 45),
    CARGO("적하보험", 80),
    SURETY("보증보험", 45),
    FIRE("화재보험", 35),
    ACCIDENT("일반상해보험", 20),
    AUTO("자동차보험", 15);

    private final String label;
    private final int riskScore;

    Product(String label, int riskScore) {
        this.label = label;
        this.riskScore = riskScore;
    }

    public String label() { return label; }

    public int riskScore() { return riskScore; }
}
