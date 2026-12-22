package com.prototype.aml.strcase;

import com.prototype.aml.core.detection.Hit;
import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.workflow.CaseAction;
import com.prototype.aml.core.workflow.CaseStatus;
import com.prototype.aml.core.workflow.CaseWorkflow;
import com.prototype.aml.core.workflow.Proposal;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** 의심거래 건. 상태는 CaseWorkflow를 거쳐서만 바뀐다. */
@Entity
@Table(name = "aml_case")
public class CaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private Rule rule;
    private String groupKey;
    private int round;
    private Long customerId;
    private Long contractId;
    @Enumerated(EnumType.STRING)
    private CaseStatus status;
    private long amount;
    private int score;
    private String reason;
    private LocalDate tradeOn;
    private String opinion;
    private String assignee;
    @Enumerated(EnumType.STRING)
    private Proposal proposal;
    private String requestedBy;
    private String decidedBy;
    private LocalDate decidedOn;
    private LocalDate reportedOn;
    private String fiuReceiptNo;
    private Instant createdAt;
    @Version
    private long version;

    @ElementCollection
    @CollectionTable(name = "aml_case_txn", joinColumns = @JoinColumn(name = "case_id"))
    @Column(name = "txn_id")
    private Set<Long> txnIds = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "aml_case_check", joinColumns = @JoinColumn(name = "case_id"))
    @Column(name = "check_no")
    private Set<Integer> checked = new HashSet<>();

    protected CaseEntity() { }

    public CaseEntity(Hit hit, int round, int score, Instant now) {
        this.rule = hit.rule();
        this.groupKey = hit.groupKey();
        this.round = round;
        this.customerId = hit.customerId();
        this.contractId = hit.contractId();
        this.status = CaseStatus.NEW;
        this.amount = hit.amount();
        this.score = score;
        this.reason = hit.reason();
        this.tradeOn = hit.tradeOn();
        this.txnIds.addAll(hit.txnIds());
        this.createdAt = now;
    }

    public void attach(Hit hit, int newScore) {
        txnIds.addAll(hit.txnIds());
        amount = Math.max(amount, hit.amount());
        score = Math.max(score, newScore);
        reason = hit.reason();
        tradeOn = hit.tradeOn();
    }

    public void start(String actor) {
        status = CaseWorkflow.next(status, CaseAction.START, null);
        assignee = actor;
    }

    public void write(Set<Integer> checks, String text) {
        checked.clear();
        checked.addAll(checks);
        opinion = text;
    }

    public void submit(Proposal kind, String actor) {
        CaseStatus to = CaseWorkflow.next(status, CaseAction.SUBMIT, kind);
        CaseWorkflow.checkInvestigated(rule, checked, opinion);
        status = to;
        proposal = kind;
        requestedBy = actor;
    }

    public void approve(String actor, LocalDate on, boolean allowSelf) {
        CaseStatus to = CaseWorkflow.next(status, CaseAction.APPROVE, proposal);
        CaseWorkflow.checkApprover(requestedBy, actor, allowSelf);
        status = to;
        decidedBy = actor;
        decidedOn = on;
    }

    public void reject() {
        status = CaseWorkflow.next(status, CaseAction.REJECT, proposal);
        proposal = null;
        requestedBy = null;
    }

    public void markReported(LocalDate on, String receiptNo) {
        status = CaseWorkflow.next(status, CaseAction.MARK_REPORTED, proposal);
        reportedOn = on;
        fiuReceiptNo = receiptNo;
    }

    public Long getId() { return id; }

    public Rule getRule() { return rule; }

    public Long getCustomerId() { return customerId; }

    public Long getContractId() { return contractId; }

    public CaseStatus getStatus() { return status; }

    public long getAmount() { return amount; }

    public int getScore() { return score; }

    public String getReason() { return reason; }

    public LocalDate getTradeOn() { return tradeOn; }

    public String getOpinion() { return opinion; }

    public String getAssignee() { return assignee; }

    public Proposal getProposal() { return proposal; }

    public String getRequestedBy() { return requestedBy; }

    public String getDecidedBy() { return decidedBy; }

    public LocalDate getDecidedOn() { return decidedOn; }

    public LocalDate getReportedOn() { return reportedOn; }

    public String getFiuReceiptNo() { return fiuReceiptNo; }

    public long getVersion() { return version; }

    public Set<Long> getTxnIds() { return Set.copyOf(txnIds); }

    public Set<Integer> getChecked() { return Set.copyOf(checked); }
}
