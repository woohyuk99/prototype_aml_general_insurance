package com.prototype.aml.txn;

import com.prototype.aml.contract.ContractEntity;
import com.prototype.aml.contract.ContractRepository;
import com.prototype.aml.core.cdd.CddPolicy;
import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.core.support.Names;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.detection.DetectionService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TxnService {
    private final TxnRepository txns;
    private final ContractRepository contracts;
    private final CustomerRepository customers;
    private final DetectionService detection;
    private final Clock clock;

    public TxnService(TxnRepository txns, ContractRepository contracts, CustomerRepository customers,
                      DetectionService detection, Clock clock) {
        this.txns = txns;
        this.contracts = contracts;
        this.customers = customers;
        this.detection = detection;
        this.clock = clock;
    }

    public record NewTxn(String policyNo, TxnType type, LocalDate tradeOn, long amount, String counterparty,
                         Relation relation, boolean cash, String branch, boolean beneficiaryVerified) { }

    public record Registered(List<Long> txnIds, List<Long> newCaseIds) { }

    /** 여러 건을 한 번에 등록한다. 한 건이라도 잘못되면 모두 등록하지 않는다. */
    @Transactional
    public Registered register(List<NewTxn> requests, String actor) {
        Map<String, ContractEntity> byNo = contracts
                .findByPolicyNoIn(requests.stream().map(NewTxn::policyNo).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ContractEntity::getPolicyNo, Function.identity()));
        for (int i = 0; i < requests.size(); i++) {
            if (!byNo.containsKey(requests.get(i).policyNo())) throw line(i, requests.size(), "증권번호가 없습니다.");
        }
        Set<Long> customerIds = byNo.values().stream().map(ContractEntity::getCustomerId).collect(Collectors.toSet());
        Set<String> vendors = requests.stream().filter(r -> r.type() == TxnType.CLAIM && r.relation() == Relation.VENDOR)
                .map(r -> Names.normalize(r.counterparty())).collect(Collectors.toSet());

        // 잠근 뒤에 읽어야 동시에 등록된 거래를 빠뜨리지 않는다.
        detection.lock(customerIds, vendors);
        Map<Long, CustomerEntity> holders = customers.findAllById(customerIds).stream()
                .collect(Collectors.toMap(CustomerEntity::getId, Function.identity()));
        List<TxnEntity> entities = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            NewTxn r = requests.get(i);
            ContractEntity contract = byNo.get(r.policyNo());
            try {
                validate(r, contract, holders.get(contract.getCustomerId()));
            } catch (AmlException e) {
                throw line(i, requests.size(), e.getMessage());
            }
            entities.add(new TxnEntity(contract.getId(), r.type(), r.tradeOn(), r.amount(), r.counterparty(), r.relation(),
                    r.cash(), r.branch(), r.beneficiaryVerified(), actor, clock.instant()));
        }
        List<Long> ids = txns.saveAllAndFlush(entities).stream().map(TxnEntity::getId).toList();
        return new Registered(ids, detection.detect(customerIds, vendors));
    }

    private void validate(NewTxn r, ContractEntity contract, CustomerEntity holder) {
        boolean change = r.type() == TxnType.PARTY_CHANGE;
        if (change ? r.amount() != 0 : r.amount() <= 0) {
            throw AmlException.violation(change ? "계약자·수익자 변경은 금액이 0이어야 합니다." : "금액은 0보다 커야 합니다.");
        }
        if (change && r.cash()) throw AmlException.violation("계약자·수익자 변경은 현금 거래일 수 없습니다.");
        if (r.relation() == Relation.VENDOR && r.type() != TxnType.CLAIM) {
            throw AmlException.violation("정비·의료기관은 보험금 지급에만 쓸 수 있습니다.");
        }
        if (r.tradeOn().isAfter(LocalDate.now(clock))) throw AmlException.violation("거래일은 오늘 이후일 수 없습니다.");
        if (r.tradeOn().isBefore(contract.getStartOn())) throw AmlException.violation("거래일이 계약일보다 빠릅니다.");
        CddPolicy.checkPayout(r.type(), contract.toModel(), holder.toModel(), r.beneficiaryVerified());
    }

    public Page<TxnEntity> byContract(long contractId, PageRequest request) {
        return txns.findByContractId(contractId, request);
    }

    private static AmlException line(int index, int size, String message) {
        return AmlException.violation(size == 1 ? message : (index + 1) + "번째 거래: " + message);
    }
}
