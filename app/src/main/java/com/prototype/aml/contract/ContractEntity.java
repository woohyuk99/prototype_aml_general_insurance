package com.prototype.aml.contract;

import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.ContractForm;
import com.prototype.aml.core.model.Product;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "contract")
public class ContractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String policyNo;
    private Long customerId;
    @Enumerated(EnumType.STRING)
    private Product product;
    private LocalDate startOn;
    private boolean maturityRefund;
    private boolean surrenderRefund;
    @Enumerated(EnumType.STRING)
    private ContractForm form;
    private String beneficiary;
    private int routeScore;
    private Instant createdAt;

    protected ContractEntity() { }

    public ContractEntity(String policyNo, long customerId, Product product, LocalDate startOn, boolean maturityRefund,
                          boolean surrenderRefund, ContractForm form, String beneficiary, int routeScore, Instant now) {
        this.policyNo = policyNo.strip();
        this.customerId = customerId;
        this.product = product;
        this.startOn = startOn;
        this.maturityRefund = maturityRefund;
        this.surrenderRefund = surrenderRefund;
        this.form = form;
        this.beneficiary = beneficiary;
        this.routeScore = routeScore;
        this.createdAt = now;
    }

    public Contract toModel() {
        return new Contract(id, customerId, product, startOn, maturityRefund, surrenderRefund, form, routeScore);
    }

    public Long getId() { return id; }

    public String getPolicyNo() { return policyNo; }

    public Long getCustomerId() { return customerId; }

    public Product getProduct() { return product; }

    public LocalDate getStartOn() { return startOn; }

    public String getBeneficiary() { return beneficiary; }
}
