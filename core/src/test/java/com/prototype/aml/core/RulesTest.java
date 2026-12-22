package com.prototype.aml.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.prototype.aml.core.cdd.CddPolicy;
import com.prototype.aml.core.cdd.CddTiming;
import com.prototype.aml.core.ctr.CtrAggregator;
import com.prototype.aml.core.ctr.CtrLine;
import com.prototype.aml.core.detection.*;
import com.prototype.aml.core.model.*;
import com.prototype.aml.core.risk.RiskGrade;
import com.prototype.aml.core.risk.RiskScorer;
import com.prototype.aml.core.risk.RiskWeights;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.core.support.BusinessDays;
import com.prototype.aml.core.support.Won;
import com.prototype.aml.core.workflow.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RulesTest {
    static final LocalDate D = LocalDate.of(2026, 12, 1);
    static final Customer KIM = new Customer(1, "김가상", CustomerType.INDIVIDUAL, 20, 20, 25, D);

    static Contract contract(boolean mat, boolean sur, ContractForm form) {
        return new Contract(10, 1, Product.LONG_TERM_SAVINGS, D.minusYears(1), mat, sur, form, 0);
    }

    static Txn txn(long id, TxnType type, LocalDate on, long amount, String who, Relation rel, boolean cash) {
        return new Txn(id, 10, type, on, amount, who, rel, cash);
    }

    static List<Rule> detect(Txn... txns) {
        Snapshot s = Snapshot.of(List.of(KIM), List.of(contract(true, true, ContractForm.SELF)), List.of(txns), List.of());
        List<Hit> hits = new ArrayList<>(DetectionEngine.detectByCustomer(s, DetectionSettings.defaults()));
        hits.addAll(DetectionEngine.detectByVendor(s, DetectionSettings.defaults()));
        return hits.stream().map(Hit::rule).sorted().toList();
    }

    @Test
    void 영업일은_주말과_공휴일을_건너뛴다() {
        Set<LocalDate> xmas = Set.of(LocalDate.of(2026, 12, 25));
        assertEquals(LocalDate.of(2026, 12, 28), BusinessDays.strDueOn(LocalDate.of(2026, 12, 22), xmas));
        assertEquals(LocalDate.of(2026, 12, 24), BusinessDays.strDueOn(LocalDate.of(2026, 12, 21), xmas));
    }

    @Test
    void 고객확인은_환급금과_계약형태로_갈린다() {
        assertEquals(CddTiming.EXEMPT, CddPolicy.timing(false, false, ContractForm.FOR_OTHER));
        assertEquals(CddTiming.BEFORE_CONTRACT, CddPolicy.timing(false, true, ContractForm.SELF));
        assertEquals(CddTiming.AT_PAYOUT, CddPolicy.timing(true, true, ContractForm.FOR_OTHER));
    }

    @Test
    void 확인하지_않은_고객에게는_지급할_수_없다() {
        Customer unverified = new Customer(1, "김가상", CustomerType.INDIVIDUAL, 20, 20, 25, null);
        Contract self = contract(true, true, ContractForm.SELF);
        assertThrows(AmlException.class, () -> CddPolicy.checkPayout(TxnType.SURRENDER, self, unverified, false));
        CddPolicy.checkPayout(TxnType.PREMIUM, self, unverified, false);
        CddPolicy.checkPayout(TxnType.CLAIM, contract(false, false, ContractForm.SELF), unverified, false);
        Contract other = contract(true, true, ContractForm.FOR_OTHER);
        assertThrows(AmlException.class, () -> CddPolicy.checkPayout(TxnType.CLAIM, other, KIM, false));
        CddPolicy.checkPayout(TxnType.CLAIM, other, unverified, true);
    }

    @Test
    void 단기해지는_기준일까지만_잡는다() {
        Txn paid = txn(1, TxnType.PREMIUM, D, 50_000_000, "김가상", Relation.SELF, false);
        assertEquals(List.of(Rule.R01), detect(paid, txn(2, TxnType.SURRENDER, D.plusDays(60), 1, "김가상", Relation.SELF, false)));
        assertEquals(List.of(), detect(paid, txn(2, TxnType.SURRENDER, D.plusDays(61), 1, "김가상", Relation.SELF, false)));
    }

    @Test
    void 현금분할은_하루라도_1천만원이면_분할로_보지_않는다() {
        assertEquals(List.of(Rule.R06), detect(cash(1, 0, 9_900_000), cash(2, 6, 9_900_000), cash(3, 3, 9_900_000)));
        assertEquals(List.of(), detect(cash(1, 0, 10_000_000), cash(2, 1, 10_000_000)));
        assertEquals(List.of(), detect(cash(1, 0, 9_900_000), cash(2, 7, 9_900_000), cash(3, 14, 9_900_000)));
    }

    @Test
    void 업체_반복청구는_90일_안의_건수로_센다() {
        Txn[] in = new Txn[6];
        Txn[] out = new Txn[6];
        for (int i = 0; i < 6; i++) {
            in[i] = txn(i, TxnType.CLAIM, D.plusDays(i * 17L), 1_000_000, "(주)가상정비", Relation.VENDOR, false);
            out[i] = txn(i, TxnType.CLAIM, D.plusDays(i * 18L), 1_000_000, "가상 정비", Relation.VENDOR, false);
        }
        assertEquals(List.of(Rule.R05), detect(in));
        assertEquals(List.of(), detect(out));
    }

    @Test
    void 끝난_건은_새_거래가_있을_때만_다시_연다() {
        Hit hit = new Hit(Rule.R02, "C10", 1, 10, Set.of(1L, 2L), 1, "", D);
        assertEquals(new HitMatcher.Decision.Create(0), HitMatcher.decide(hit, List.of()));
        assertEquals(new HitMatcher.Decision.Ignore(),
                HitMatcher.decide(hit, List.of(new HitMatcher.Existing(7, false, Set.of(1L, 2L)))));
        assertEquals(new HitMatcher.Decision.Create(1),
                HitMatcher.decide(hit, List.of(new HitMatcher.Existing(7, false, Set.of(1L)))));
        assertEquals(new HitMatcher.Decision.Attach(8, Set.of(2L)), HitMatcher.decide(hit,
                List.of(new HitMatcher.Existing(7, false, Set.of()), new HitMatcher.Existing(8, true, Set.of(1L)))));
    }

    @Test
    void 결재_순서를_건너뛸_수_없다() {
        assertEquals(CaseStatus.REPORT_DECIDED, CaseWorkflow.next(CaseStatus.WAITING_APPROVAL, CaseAction.APPROVE, Proposal.REPORT));
        assertEquals(CaseStatus.EXCLUDED, CaseWorkflow.next(CaseStatus.WAITING_APPROVAL, CaseAction.APPROVE, Proposal.EXCLUDE));
        assertThrows(AmlException.class, () -> CaseWorkflow.next(CaseStatus.INVESTIGATING, CaseAction.APPROVE, Proposal.REPORT));
        assertThrows(AmlException.class, () -> CaseWorkflow.next(CaseStatus.EXCLUDED, CaseAction.MARK_REPORTED, null));
        assertThrows(AmlException.class, () -> CaseWorkflow.checkInvestigated(Rule.R01, Set.of(0, 1), "충분히 긴 조사 의견입니다"));
        assertThrows(AmlException.class, () -> CaseWorkflow.checkInvestigated(Rule.R01, Set.of(0, 1, 2), "짧음"));
        assertThrows(AmlException.class, () -> CaseWorkflow.checkApprover("a", "a", false));
        CaseWorkflow.checkApprover("a", "a", true);
    }

    @Test
    void 고액현금은_낸_돈과_받은_돈을_따로_더한다() {
        List<CtrLine> lines = CtrAggregator.aggregate(List.of(cash(1, 0, 6_000_000), cash(2, 0, 4_000_000),
                txn(3, TxnType.CLAIM, D, 9_000_000, "김가상", Relation.SELF, true)), t -> 1L);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).reportable());
        assertEquals(D.plusDays(30), lines.get(0).dueOn());
        assertTrue(!lines.get(1).reportable());
    }

    @Test
    void 위험점수와_금액표시() {
        assertEquals(40, RiskScorer.score(KIM, List.of(contract(true, true, ContractForm.SELF)), RiskWeights.DEFAULT));
        assertEquals(RiskGrade.MEDIUM, RiskGrade.of(40));
        assertNull(CddPolicy.nextDueOn(null, RiskGrade.HIGH));
        assertEquals("4억 8,000만원", Won.format(480_000_000));
        assertEquals("950만원", Won.format(9_500_000));
    }

    private static Txn cash(long id, int day, long amount) {
        return txn(id, TxnType.PREMIUM, D.plusDays(day), amount, "김가상", Relation.SELF, true);
    }
}
