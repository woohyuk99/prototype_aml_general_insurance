package com.prototype.aml.core.model;

/** 거래 상대방과 계약자·수익자의 관계 */
public enum Relation {
    SELF("본인"), VERIFIED("관계 확인됨"), UNVERIFIED("관계 미확인"), VENDOR("정비·의료기관");

    private final String label;

    Relation(String label) { this.label = label; }

    public String label() { return label; }
}
