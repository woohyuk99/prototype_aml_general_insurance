package com.prototype.aml.setting;

import com.prototype.aml.core.risk.RiskWeights;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 항상 1번 행 하나만 쓴다. */
@Entity
@Table(name = "risk_weight")
public class RiskWeightEntity {
    static final int ID = 1;

    @Id
    private Integer id;
    private int customerType;
    private int country;
    private int product;
    private int channel;

    protected RiskWeightEntity() { }

    public void change(RiskWeights w) {
        customerType = w.customerType();
        country = w.country();
        product = w.product();
        channel = w.channel();
    }

    public RiskWeights toModel() { return new RiskWeights(customerType, country, product, channel); }
}
