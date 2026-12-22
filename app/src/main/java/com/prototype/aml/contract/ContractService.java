package com.prototype.aml.contract;

import com.prototype.aml.core.cdd.CddPolicy;
import com.prototype.aml.core.cdd.CddTiming;
import com.prototype.aml.core.model.ContractForm;
import com.prototype.aml.core.model.Product;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.detection.DetectionService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ContractService {
    private final ContractRepository contracts;
    private final CustomerRepository customers;
    private final DetectionService detection;
    private final Clock clock;

    public ContractService(ContractRepository contracts, CustomerRepository customers, DetectionService detection, Clock clock) {
        this.contracts = contracts;
        this.customers = customers;
        this.detection = detection;
        this.clock = clock;
    }

    public record NewContract(String policyNo, long customerId, Product product, LocalDate startOn, boolean maturityRefund,
                              boolean surrenderRefund, ContractForm form, String beneficiary, int routeScore) { }

    public record ContractView(long id, String policyNo, long customerId, Product product, LocalDate startOn,
                               String beneficiary, CddTiming cddTiming) {
        static ContractView of(ContractEntity e) {
            return new ContractView(e.getId(), e.getPolicyNo(), e.getCustomerId(), e.getProduct(), e.getStartOn(),
                    e.getBeneficiary(), CddPolicy.timing(e.toModel()));
        }
    }

    public record Created(ContractView contract, List<Long> newCaseIds) { }

    @Transactional
    public Created create(NewContract r) {
        CustomerEntity holder = customers.findById(r.customerId()).orElseThrow(() -> AmlException.notFound("고객"));
        CddPolicy.checkContract(CddPolicy.timing(r.maturityRefund(), r.surrenderRefund(), r.form()), holder.toModel());
        if (r.startOn().isAfter(LocalDate.now(clock))) throw AmlException.violation("계약일은 오늘 이후일 수 없습니다.");
        if (r.routeScore() > 0 && r.product() != Product.CARGO) {
            throw AmlException.violation("항로 위험점수는 적하보험에만 넣습니다.");
        }
        if (contracts.existsByPolicyNo(r.policyNo().strip())) throw AmlException.conflict("이미 등록된 증권번호입니다.");

        detection.lock(Set.of(r.customerId()), Set.of());
        ContractEntity saved = contracts.saveAndFlush(new ContractEntity(r.policyNo(), r.customerId(), r.product(), r.startOn(),
                r.maturityRefund(), r.surrenderRefund(), r.form(), r.beneficiary(), r.routeScore(), clock.instant()));
        return new Created(ContractView.of(saved), detection.detect(Set.of(r.customerId()), Set.of()));
    }

    public List<ContractView> byCustomer(long customerId) {
        return contracts.findByCustomerIdIn(List.of(customerId)).stream().map(ContractView::of).toList();
    }
}
