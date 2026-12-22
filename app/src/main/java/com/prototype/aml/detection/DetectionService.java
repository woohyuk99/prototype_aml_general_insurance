package com.prototype.aml.detection;

import com.prototype.aml.strcase.CaseEntity;
import com.prototype.aml.strcase.CaseHistoryEntity;
import com.prototype.aml.strcase.CaseHistoryRepository;
import com.prototype.aml.strcase.CaseRepository;
import com.prototype.aml.contract.ContractEntity;
import com.prototype.aml.contract.ContractRepository;
import com.prototype.aml.core.detection.CaseScore;
import com.prototype.aml.core.detection.DetectionEngine;
import com.prototype.aml.core.detection.DetectionSettings;
import com.prototype.aml.core.detection.Hit;
import com.prototype.aml.core.detection.HitMatcher;
import com.prototype.aml.core.detection.Snapshot;
import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.core.risk.RiskScorer;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.setting.SettingService;
import com.prototype.aml.txn.TxnEntity;
import com.prototype.aml.txn.TxnRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 바뀐 고객과 업체만 다시 계산해 의심거래 건을 만들거나 기존 건에 거래를 덧붙인다. */
@Service
public class DetectionService {
    static final String SYSTEM = "system";

    private final CustomerRepository customers;
    private final ContractRepository contracts;
    private final TxnRepository txns;
    private final CaseRepository cases;
    private final CaseHistoryRepository history;
    private final SettingService settings;
    private final DetectionLock lock;
    private final Clock clock;

    public DetectionService(CustomerRepository customers, ContractRepository contracts, TxnRepository txns,
                            CaseRepository cases, CaseHistoryRepository history, SettingService settings,
                            DetectionLock lock, Clock clock) {
        this.customers = customers;
        this.contracts = contracts;
        this.txns = txns;
        this.cases = cases;
        this.history = history;
        this.settings = settings;
        this.lock = lock;
        this.clock = clock;
    }

    /** 고객, 업체 순서와 정렬 순서를 지켜 잠가 교착을 피한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(Set<Long> customerIds, Set<String> vendorKeys) {
        new TreeSet<>(customerIds).forEach(id -> lock.acquire("U" + id));
        new TreeSet<>(vendorKeys).forEach(key -> lock.acquire("V" + key));
    }

    /** lock을 먼저 부른 트랜잭션 안에서만 쓴다. @return 새로 만든 건 번호 */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Long> detect(Set<Long> customerIds, Set<String> vendorKeys) {
        DetectionSettings set = settings.detection();
        List<Hit> hits = new ArrayList<>();
        if (!customerIds.isEmpty()) hits.addAll(DetectionEngine.detectByCustomer(snapshot(customerIds), set));
        if (!vendorKeys.isEmpty()) hits.addAll(DetectionEngine.detectByVendor(vendorSnapshot(vendorKeys), set));
        List<Long> created = new ArrayList<>();
        for (Hit hit : hits) apply(hit, created);
        return created;
    }

    private void apply(Hit hit, List<Long> created) {
        List<CaseEntity> same = cases.findByRuleAndGroupKey(hit.rule(), hit.groupKey());
        HitMatcher.Decision decision = HitMatcher.decide(hit, same.stream()
                .map(c -> new HitMatcher.Existing(c.getId(), c.getStatus().isOpen(), c.getTxnIds())).toList());
        switch (decision) {
            case HitMatcher.Decision.Ignore ignored -> { }
            case HitMatcher.Decision.Attach attach -> {
                CaseEntity c = same.stream().filter(x -> x.getId() == attach.caseId()).findFirst().orElseThrow();
                c.attach(hit, score(hit));
                history.save(new CaseHistoryEntity(c.getId(), SYSTEM, "거래 추가",
                        "거래 " + attach.newTxnIds().size() + "건을 덧붙였습니다.", clock.instant()));
            }
            case HitMatcher.Decision.Create create -> {
                CaseEntity c = cases.save(new CaseEntity(hit, create.round(), score(hit), clock.instant()));
                history.save(new CaseHistoryEntity(c.getId(), SYSTEM, "탐지", hit.reason(), clock.instant()));
                created.add(c.getId());
            }
        }
    }

    private int score(Hit hit) {
        Customer customer = customers.findById(hit.customerId()).orElseThrow().toModel();
        List<Contract> own = contracts.findByCustomerIdIn(List.of(hit.customerId())).stream().map(ContractEntity::toModel).toList();
        boolean unverified = txns.findAllById(hit.txnIds()).stream().map(TxnEntity::toModel)
                .anyMatch(t -> t.relation() == Relation.UNVERIFIED);
        return CaseScore.of(hit.rule(), hit.amount(), unverified, RiskScorer.score(customer, own, settings.weights()));
    }

    private Snapshot snapshot(Set<Long> customerIds) {
        List<Contract> own = contracts.findByCustomerIdIn(customerIds).stream().map(ContractEntity::toModel).toList();
        List<Txn> all = own.isEmpty() ? List.of() : txns.findByContractIdIn(own.stream().map(Contract::id).toList()).stream()
                .map(TxnEntity::toModel).toList();
        return Snapshot.of(customers.findAllById(customerIds).stream().map(CustomerEntity::toModel).toList(), own, all,
                settings.watchList());
    }

    private Snapshot vendorSnapshot(Set<String> vendorKeys) {
        List<Txn> claims = txns.findByTypeAndRelationAndCounterpartyKeyIn(TxnType.CLAIM, Relation.VENDOR, vendorKeys)
                .stream().map(TxnEntity::toModel).toList();
        Set<Long> contractIds = claims.stream().map(Txn::contractId).collect(Collectors.toSet());
        return Snapshot.of(List.of(), contracts.findAllById(contractIds).stream().map(ContractEntity::toModel).toList(),
                claims, List.of());
    }
}
