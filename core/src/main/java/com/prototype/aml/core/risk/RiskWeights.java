package com.prototype.aml.core.risk;

import com.prototype.aml.core.support.AmlException;

public record RiskWeights(int customerType, int country, int product, int channel) {
    public static final RiskWeights DEFAULT = new RiskWeights(30, 25, 30, 15);

    public RiskWeights {
        if (customerType < 0 || country < 0 || product < 0 || channel < 0 || customerType + country + product + channel == 0) {
            throw AmlException.violation("가중치는 0 이상이고 합이 0보다 커야 합니다.");
        }
    }

    int sum() { return customerType + country + product + channel; }
}
