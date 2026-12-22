package com.prototype.aml.customer;

import com.prototype.aml.contract.ContractEntity;
import com.prototype.aml.contract.ContractRepository;
import com.prototype.aml.core.cdd.CddPolicy;
import com.prototype.aml.core.cdd.CddTiming;
import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.CustomerType;
import com.prototype.aml.core.risk.RiskGrade;
import com.prototype.aml.core.risk.RiskScorer;
import com.prototype.aml.core.risk.RiskWeights;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.setting.SettingService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private final CustomerRepository customers;
    private final ContractRepository contracts;
    private final SettingService settings;
    private final Clock clock;

    public CustomerService(CustomerRepository customers, ContractRepository contracts, SettingService settings, Clock clock) {
        this.customers = customers;
        this.contracts = contracts;
        this.settings = settings;
        this.clock = clock;
    }

    public record CustomerView(long id, String name, CustomerType type, int riskScore, RiskGrade riskGrade,
                               LocalDate lastCddOn, String lastCddBy, LocalDate nextCddOn, boolean cddRequired,
                               boolean cddOverdue, List<String> requiredItems) { }

    @Transactional
    public CustomerView create(String name, CustomerType type, int typeScore, int countryScore, int channelScore) {
        return view(customers.save(new CustomerEntity(name, type, typeScore, countryScore, channelScore, clock.instant())),
                List.of(), settings.weights());
    }

    public CustomerView get(long id) {
        CustomerEntity e = find(id);
        return view(e, contractsOf(List.of(id)), settings.weights());
    }

    public Page<CustomerView> search(String nameKey, PageRequest request) {
        Page<CustomerEntity> page = customers.findByNameKeyContaining(nameKey, request);
        List<Contract> own = contractsOf(page.getContent().stream().map(CustomerEntity::getId).toList());
        RiskWeights weights = settings.weights();
        return page.map(e -> view(e, own, weights));
    }

    /** 등급에 맞는 확인 항목을 모두 마쳤을 때만 고객확인을 완료한다. */
    @Transactional
    public CustomerView completeCdd(long id, Set<String> checkedItems, String actor) {
        CustomerEntity e = find(id);
        List<Contract> own = contractsOf(List.of(id));
        RiskWeights weights = settings.weights();
        List<String> missing = view(e, own, weights).requiredItems().stream().filter(i -> !checkedItems.contains(i)).toList();
        if (!missing.isEmpty()) throw AmlException.violation("확인하지 않은 항목이 있습니다: " + String.join(", ", missing));
        e.completeCdd(LocalDate.now(clock), actor);
        return view(e, own, weights);
    }

    private CustomerView view(CustomerEntity e, List<Contract> contracts, RiskWeights weights) {
        Customer c = e.toModel();
        List<Contract> own = contracts.stream().filter(x -> x.customerId() == c.id()).toList();
        int score = RiskScorer.score(c, own, weights);
        RiskGrade grade = RiskGrade.of(score);
        LocalDate next = CddPolicy.nextDueOn(c.lastCddOn(), grade);
        boolean required = own.isEmpty() || own.stream().anyMatch(x -> CddPolicy.timing(x) != CddTiming.EXEMPT);
        boolean overdue = required && (next == null || next.isBefore(LocalDate.now(clock)));
        return new CustomerView(c.id(), c.name(), c.type(), score, grade, c.lastCddOn(), e.getLastCddBy(), next, required,
                overdue, CddPolicy.requiredItems(c.type(), grade));
    }

    private List<Contract> contractsOf(List<Long> customerIds) {
        return contracts.findByCustomerIdIn(customerIds).stream().map(ContractEntity::toModel).toList();
    }

    private CustomerEntity find(long id) { return customers.findById(id).orElseThrow(() -> AmlException.notFound("고객")); }
}
