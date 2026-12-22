package com.prototype.aml.core.detection;

public enum Stage {
    UNDERWRITING("청약"), PREMIUM("납입"), CHANGE("변경"), CLAIM("보험금"), REFUND("해지·환급");

    private final String label;

    Stage(String label) { this.label = label; }

    public String label() { return label; }
}
