package com.prototype.aml.txn;

import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.core.support.Names;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** 등록한 거래는 고치지 않는다. 잘못 넣었으면 반대 거래로 바로잡는다. */
@Entity
@Table(name = "txn")
public class TxnEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long contractId;
    @Enumerated(EnumType.STRING)
    private TxnType type;
    private LocalDate tradeOn;
    private long amount;
    private String counterparty;
    private String counterpartyKey;
    @Enumerated(EnumType.STRING)
    private Relation relation;
    private boolean cash;
    private String branch;
    private boolean beneficiaryVerified;
    private String createdBy;
    private Instant createdAt;

    protected TxnEntity() { }

    public TxnEntity(long contractId, TxnType type, LocalDate tradeOn, long amount, String counterparty, Relation relation,
                     boolean cash, String branch, boolean beneficiaryVerified, String createdBy, Instant now) {
        this.contractId = contractId;
        this.type = type;
        this.tradeOn = tradeOn;
        this.amount = amount;
        this.counterparty = counterparty.strip();
        this.counterpartyKey = Names.normalize(counterparty);
        this.relation = relation;
        this.cash = cash;
        this.branch = branch;
        this.beneficiaryVerified = beneficiaryVerified;
        this.createdBy = createdBy;
        this.createdAt = now;
    }

    public Txn toModel() { return new Txn(id, contractId, type, tradeOn, amount, counterparty, relation, cash); }

    public Long getId() { return id; }

    public Long getContractId() { return contractId; }

    public String getBranch() { return branch; }
}
