package com.prototype.aml.ctr;

import com.prototype.aml.contract.ContractEntity;
import com.prototype.aml.contract.ContractRepository;
import com.prototype.aml.core.ctr.CashDirection;
import com.prototype.aml.core.ctr.CtrAggregator;
import com.prototype.aml.core.ctr.CtrLine;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.txn.TxnEntity;
import com.prototype.aml.txn.TxnRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CtrService {
    private static final int MAX_RANGE_DAYS = 92;

    private final TxnRepository txns;
    private final ContractRepository contracts;
    private final CustomerRepository customers;
    private final CtrReportRepository reports;
    private final Clock clock;

    public CtrService(TxnRepository txns, ContractRepository contracts, CustomerRepository customers,
                      CtrReportRepository reports, Clock clock) {
        this.txns = txns;
        this.contracts = contracts;
        this.customers = customers;
        this.reports = reports;
        this.clock = clock;
    }

    public enum State { NOT_REQUIRED, PENDING, REPORTED, CHANGED_AFTER_REPORT }

    public record CtrView(long customerId, String customerName, LocalDate tradeOn, CashDirection direction, long total,
                          LocalDate dueOn, State state) { }

    public List<CtrView> list(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || to.isAfter(from.plusDays(MAX_RANGE_DAYS))) {
            throw AmlException.violation("조회 기간은 " + MAX_RANGE_DAYS + "일까지입니다.");
        }
        List<CtrLine> lines = aggregate(from, to);
        List<CtrReportEntity> done = reports.findByTradeOnBetween(from, to);
        Map<Long, String> names = customers.findAllById(lines.stream().map(CtrLine::customerId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(CustomerEntity::getId, CustomerEntity::getName));
        return lines.stream().map(l -> new CtrView(l.customerId(), names.get(l.customerId()), l.tradeOn(), l.direction(),
                l.total(), l.reportable() ? l.dueOn() : null, state(l, done))).toList();
    }

    /** FIU 보고 시스템에서 보고한 뒤 완료 사실만 기록한다. */
    @Transactional
    public CtrView markReported(long customerId, LocalDate tradeOn, CashDirection direction, long expectedTotal, String actor) {
        CtrLine line = aggregate(tradeOn, tradeOn).stream()
                .filter(l -> l.customerId() == customerId && l.direction() == direction).findFirst()
                .orElseThrow(() -> AmlException.notFound("현금 거래"));
        if (!line.reportable()) throw AmlException.violation("1천만원에 못 미쳐 보고 대상이 아닙니다.");
        if (line.total() != expectedTotal) throw AmlException.conflict("그사이 합계가 바뀌었습니다. 다시 조회하세요.");
        if (state(line, reports.findByTradeOnBetween(tradeOn, tradeOn)) == State.REPORTED) {
            throw AmlException.conflict("이미 보고한 거래입니다.");
        }
        reports.save(new CtrReportEntity(line, actor, clock.instant()));
        String name = customers.findById(customerId).orElseThrow().getName();
        return new CtrView(customerId, name, tradeOn, direction, line.total(), line.dueOn(), State.REPORTED);
    }

    private List<CtrLine> aggregate(LocalDate from, LocalDate to) {
        List<TxnEntity> cash = txns.findByCashTrueAndTradeOnBetween(from, to);
        Map<Long, Long> holder = contracts.findAllById(cash.stream().map(TxnEntity::getContractId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(ContractEntity::getId, ContractEntity::getCustomerId));
        return CtrAggregator.aggregate(cash.stream().map(TxnEntity::toModel).toList(), t -> holder.get(t.contractId()));
    }

    private static State state(CtrLine line, List<CtrReportEntity> done) {
        if (!line.reportable()) return State.NOT_REQUIRED;
        if (done.stream().anyMatch(r -> r.covers(line))) return State.REPORTED;
        return done.stream().anyMatch(r -> r.sameGroup(line)) ? State.CHANGED_AFTER_REPORT : State.PENDING;
    }
}
