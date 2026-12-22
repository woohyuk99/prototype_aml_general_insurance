package com.prototype.aml.strcase;

import com.prototype.aml.common.PageResponse;
import com.prototype.aml.config.AmlProperties;
import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.detection.Stage;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.core.support.BusinessDays;
import com.prototype.aml.core.workflow.CaseStatus;
import com.prototype.aml.core.workflow.Proposal;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.setting.SettingService;
import com.prototype.aml.txn.TxnEntity;
import com.prototype.aml.txn.TxnRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CaseService {
    private final CaseRepository cases;
    private final CaseHistoryRepository history;
    private final CustomerRepository customers;
    private final TxnRepository txns;
    private final SettingService settings;
    private final AmlProperties properties;
    private final Clock clock;

    public CaseService(CaseRepository cases, CaseHistoryRepository history, CustomerRepository customers, TxnRepository txns,
                       SettingService settings, AmlProperties properties, Clock clock) {
        this.cases = cases;
        this.history = history;
        this.customers = customers;
        this.txns = txns;
        this.settings = settings;
        this.properties = properties;
        this.clock = clock;
    }

    public record CaseSummary(long id, Rule rule, String title, Stage stage, CaseStatus status, String customerName,
                              long amount, int score, LocalDate tradeOn, LocalDate reportDueOn, long version) { }

    public record CheckItem(int no, String label, boolean checked) { }

    public record HistoryLine(Instant at, String actor, String action, String detail) { }

    public record CaseDetail(CaseSummary summary, long customerId, long contractId, String reason, List<Txn> transactions,
                             List<CheckItem> checks, String opinion, String assignee, Proposal proposal, String requestedBy,
                             String decidedBy, LocalDate decidedOn, LocalDate reportedOn, String fiuReceiptNo,
                             List<HistoryLine> history) { }

    public record StageTotal(Stage stage, String label, long count, long amount) { }

    public record Dashboard(List<StageTotal> stages, LocalDate nearestReportDueOn, long dueCount, long overdueCount) { }

    public PageResponse<CaseSummary> search(Set<CaseStatus> statuses, Stage stage, PageRequest request) {
        List<Rule> rules = Arrays.stream(Rule.values()).filter(r -> stage == null || r.stage() == stage).toList();
        Page<CaseEntity> page = cases.findByStatusInAndRuleIn(statuses, rules, request);
        Map<Long, String> names = names(page.getContent());
        Set<LocalDate> holidays = settings.holidays();
        return PageResponse.of(page, c -> summary(c, names, holidays));
    }

    public CaseDetail get(long id) { return detail(find(id)); }

    public Dashboard dashboard() {
        Map<Stage, List<RuleTotal>> totals = cases.totalsByRule(CaseStatus.OPEN).stream()
                .collect(Collectors.groupingBy(t -> t.rule().stage()));
        List<StageTotal> stages = Arrays.stream(Stage.values()).map(s -> {
            List<RuleTotal> own = totals.getOrDefault(s, List.of());
            return new StageTotal(s, s.label(), own.stream().mapToLong(RuleTotal::count).sum(),
                    own.stream().mapToLong(RuleTotal::amount).sum());
        }).toList();
        Set<LocalDate> holidays = settings.holidays();
        List<LocalDate> dues = cases.findByStatus(CaseStatus.REPORT_DECIDED).stream()
                .map(c -> BusinessDays.strDueOn(c.getDecidedOn(), holidays)).toList();
        LocalDate nearest = dues.stream().min(Comparator.naturalOrder()).orElse(null);
        LocalDate today = LocalDate.now(clock);
        return new Dashboard(stages, nearest, dues.stream().filter(d -> d.equals(nearest)).count(),
                dues.stream().filter(d -> d.isBefore(today)).count());
    }

    @Transactional
    public CaseDetail start(long id, long version, String actor) {
        return change(id, version, actor, "조사 시작", null, c -> c.start(actor));
    }

    @Transactional
    public CaseDetail write(long id, long version, Set<Integer> checks, String opinion, String actor) {
        return change(id, version, actor, "의견 저장", null, c -> {
            if (c.getStatus() != CaseStatus.INVESTIGATING) throw AmlException.conflict("조사 중인 건만 의견을 쓸 수 있습니다.");
            if (checks.stream().anyMatch(n -> n == null || n < 0 || n >= c.getRule().checks().size())) {
                throw AmlException.violation("없는 확인 항목입니다.");
            }
            c.write(checks, opinion);
        });
    }

    @Transactional
    public CaseDetail submit(long id, long version, Proposal proposal, String actor) {
        return change(id, version, actor, proposal == Proposal.REPORT ? "보고 결재 요청" : "보고 제외 요청", null,
                c -> c.submit(proposal, actor));
    }

    @Transactional
    public CaseDetail approve(long id, long version, String actor) {
        return change(id, version, actor, "승인", null,
                c -> c.approve(actor, LocalDate.now(clock), properties.allowSelfApproval()));
    }

    @Transactional
    public CaseDetail reject(long id, long version, String reason, String actor) {
        return change(id, version, actor, "반려", reason, CaseEntity::reject);
    }

    /** FIU 보고 시스템에서 보고한 뒤 접수번호를 남긴다. 이 메서드는 FIU로 아무것도 보내지 않는다. */
    @Transactional
    public CaseDetail markReported(long id, long version, String receiptNo, String actor) {
        return change(id, version, actor, "FIU 보고 완료", "접수번호 " + receiptNo,
                c -> c.markReported(LocalDate.now(clock), receiptNo));
    }

    private CaseDetail change(long id, long version, String actor, String action, String detail, Consumer<CaseEntity> work) {
        CaseEntity c = find(id);
        // 화면에서 본 뒤 거래가 덧붙거나 다른 사람이 처리했으면 다시 보게 한다.
        if (c.getVersion() != version) throw AmlException.conflict("그사이 내용이 바뀌었습니다. 다시 조회한 뒤 처리하세요.");
        work.accept(c);
        cases.saveAndFlush(c);
        history.save(new CaseHistoryEntity(id, actor, action, detail, clock.instant()));
        return detail(c);
    }

    private CaseEntity find(long id) { return cases.findById(id).orElseThrow(() -> AmlException.notFound("의심거래 건")); }

    private CaseDetail detail(CaseEntity c) {
        List<Txn> evidence = txns.findAllById(c.getTxnIds()).stream().map(TxnEntity::toModel)
                .sorted(Comparator.comparing(Txn::tradeOn).thenComparing(Txn::id)).toList();
        List<String> labels = c.getRule().checks();
        List<CheckItem> checks = IntStream.range(0, labels.size())
                .mapToObj(i -> new CheckItem(i, labels.get(i), c.getChecked().contains(i))).toList();
        List<HistoryLine> lines = history.findByCaseIdOrderById(c.getId()).stream()
                .map(h -> new HistoryLine(h.getCreatedAt(), h.getActor(), h.getAction(), h.getDetail())).toList();
        return new CaseDetail(summary(c, names(List.of(c)), settings.holidays()), c.getCustomerId(), c.getContractId(),
                c.getReason(), evidence, checks, c.getOpinion(), c.getAssignee(), c.getProposal(), c.getRequestedBy(),
                c.getDecidedBy(), c.getDecidedOn(), c.getReportedOn(), c.getFiuReceiptNo(), lines);
    }

    private Map<Long, String> names(Collection<CaseEntity> list) {
        return customers.findAllById(list.stream().map(CaseEntity::getCustomerId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(CustomerEntity::getId, CustomerEntity::getName));
    }

    private static CaseSummary summary(CaseEntity c, Map<Long, String> names, Set<LocalDate> holidays) {
        LocalDate due = c.getStatus() == CaseStatus.REPORT_DECIDED ? BusinessDays.strDueOn(c.getDecidedOn(), holidays) : null;
        return new CaseSummary(c.getId(), c.getRule(), c.getRule().title(), c.getRule().stage(), c.getStatus(),
                names.get(c.getCustomerId()), c.getAmount(), c.getScore(), c.getTradeOn(), due, c.getVersion());
    }
}
