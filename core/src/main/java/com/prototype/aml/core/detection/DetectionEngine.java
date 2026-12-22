package com.prototype.aml.core.detection;

import static java.time.temporal.ChronoUnit.DAYS;

import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.core.model.WatchEntry;
import com.prototype.aml.core.support.Names;
import com.prototype.aml.core.support.Won;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** 탐지 기준 9개를 계산한다. DB와 Spring을 모르는 순수 계산이라 단위 테스트만으로 검증할 수 있다. */
public final class DetectionEngine {
    static final long LARGE_PREMIUM = 50_000_000L;
    static final long CTR_LIMIT = 10_000_000L;
    static final int VENDOR_WINDOW_DAYS = 90;
    static final int CASH_WINDOW_DAYS = 7;

    private DetectionEngine() { }

    /** 고객 한 명 안에서 끝나는 기준(R05를 뺀 전부). snapshot에는 해당 고객의 계약과 거래가 모두 있어야 한다. */
    public static List<Hit> detectByCustomer(Snapshot s, DetectionSettings set) {
        List<Hit> hits = new ArrayList<>();
        Map<Long, List<Txn>> byContract = s.txns().stream().collect(Collectors.groupingBy(Txn::contractId));
        for (Contract c : s.contracts().values()) {
            List<Txn> txns = byContract.getOrDefault(c.id(), List.of());
            List<Txn> premiums = txns.stream().filter(t -> t.type() == TxnType.PREMIUM).toList();
            for (Txn t : txns) {
                earlySurrender(c, premiums, t, set, hits);
                payoutAfterChange(c, txns, premiums, t, set, hits);
                refundToStranger(c, premiums, t, set, hits);
                claimToStranger(c, t, set, hits);
            }
            thirdPartyPremium(s, c, premiums, set, hits);
            riskyRoute(c, txns, premiums, set, hits);
        }
        splitCash(s, set, hits);
        watchList(s, set, hits);
        return hits;
    }

    private static void earlySurrender(Contract c, List<Txn> premiums, Txn t, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R01) || t.type() != TxnType.SURRENDER) return;
        Txn paid = lastBefore(premiums, t.tradeOn(), p -> p.amount() >= LARGE_PREMIUM);
        if (paid == null) return;
        long days = DAYS.between(paid.tradeOn(), t.tradeOn());
        if (days > set.threshold(Rule.R01)) return;
        hits.add(hit(Rule.R01, "T" + t.id(), c, List.of(paid, t), paid.amount(),
                "%s을 낸 지 %d일 만에 해지하고 %s을 %s(%s) 계좌로 받는 거래입니다.".formatted(Won.format(paid.amount()), days,
                        Won.format(t.amount()), t.counterparty(), t.relation().label())));
    }

    private static void payoutAfterChange(Contract c, List<Txn> txns, List<Txn> premiums, Txn t,
                                          DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R03) || (t.type() != TxnType.SURRENDER && t.type() != TxnType.CLAIM)) return;
        Txn change = lastBefore(txns, t.tradeOn(), x -> x.type() == TxnType.PARTY_CHANGE);
        if (change == null) return;
        long days = DAYS.between(change.tradeOn(), t.tradeOn());
        if (days > set.threshold(Rule.R03)) return;
        List<Txn> evidence = new ArrayList<>();
        if (!premiums.isEmpty()) evidence.add(premiums.getLast());
        evidence.add(change);
        evidence.add(t);
        hits.add(hit(Rule.R03, "T" + t.id(), c, evidence, t.amount(),
                "계약자나 수익자를 %s(으)로 바꾼 지 %d일 만에 %s %s이 발생했습니다.".formatted(change.counterparty(), days,
                        t.type().label(), Won.format(t.amount()))));
    }

    private static void refundToStranger(Contract c, List<Txn> premiums, Txn t, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R04) || t.type() != TxnType.REFUND || t.amount() < set.won(Rule.R04)) return;
        String payee = Names.normalize(t.counterparty());
        if (premiums.stream().anyMatch(p -> Names.normalize(p.counterparty()).equals(payee))) return;
        List<Txn> evidence = new ArrayList<>();
        if (!premiums.isEmpty()) evidence.add(premiums.getLast());
        evidence.add(t);
        hits.add(hit(Rule.R04, "T" + t.id(), c, evidence, t.amount(),
                "과오납 보험료 %s을 보험료를 낸 적이 없는 %s(%s) 계좌로 돌려주는 거래입니다.".formatted(Won.format(t.amount()),
                        t.counterparty(), t.relation().label())));
    }

    private static void claimToStranger(Contract c, Txn t, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R08) || t.type() != TxnType.CLAIM || t.relation() != Relation.UNVERIFIED
                || t.amount() < set.won(Rule.R08)) return;
        hits.add(hit(Rule.R08, "T" + t.id(), c, List.of(t), t.amount(),
                "보험금 %s을 수익자와 관계가 확인되지 않은 %s 계좌로 보내는 거래입니다.".formatted(Won.format(t.amount()),
                        t.counterparty())));
    }

    private static void thirdPartyPremium(Snapshot s, Contract c, List<Txn> premiums, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R02)) return;
        List<Txn> others = premiums.stream().filter(t -> t.relation() == Relation.UNVERIFIED).toList();
        long total = sum(others);
        if (others.isEmpty() || total < set.won(Rule.R02)) return;
        long people = others.stream().map(t -> Names.normalize(t.counterparty())).distinct().count();
        hits.add(hit(Rule.R02, "C" + c.id(), c, others, total,
                "%s 계약의 보험료 %s을 관계가 확인되지 않은 %d명이 냈습니다.".formatted(s.customers().get(c.customerId()).name(),
                        Won.format(total), people)));
    }

    private static void riskyRoute(Contract c, List<Txn> txns, List<Txn> premiums, DetectionSettings set, List<Hit> hits) {
        int limit = set.threshold(Rule.R07);
        if (!set.on(Rule.R07) || c.routeScore() < limit) return;
        hits.add(new Hit(Rule.R07, "C" + c.id(), c.customerId(), c.id(), ids(txns), sum(premiums),
                "적하보험 항로 위험점수가 %d점으로 기준 %d점을 넘습니다.".formatted(c.routeScore(), limit), c.startOn()));
    }

    private static void splitCash(Snapshot s, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R06)) return;
        Map<Long, List<Txn>> byCustomer = s.txns().stream().filter(t -> t.cash() && t.type() == TxnType.PREMIUM)
                .collect(Collectors.groupingBy(t -> s.contracts().get(t.contractId()).customerId()));
        byCustomer.forEach((customerId, txns) -> {
            List<Txn> w = bestWindow(txns, CASH_WINDOW_DAYS, x -> isSplit(x, set.won(Rule.R06)));
            if (w == null) return;
            long days = w.stream().map(Txn::tradeOn).distinct().count();
            hits.add(hit(Rule.R06, "U" + customerId, s.contracts().get(w.getLast().contractId()), w, sum(w),
                    "하루 1천만원에 못 미치는 현금을 7일 안에 %d일에 나눠 모두 %s 냈습니다.".formatted(days, Won.format(sum(w)))));
        });
    }

    /** 이틀 이상 나눠 냈고, 날마다 1천만원 미만이며, 합계는 기준을 넘는가 */
    private static boolean isSplit(List<Txn> txns, long limit) {
        Map<LocalDate, Long> daily = txns.stream()
                .collect(Collectors.groupingBy(Txn::tradeOn, Collectors.summingLong(Txn::amount)));
        return daily.size() > 1 && daily.values().stream().allMatch(a -> a < CTR_LIMIT) && sum(txns) >= limit;
    }

    private static void watchList(Snapshot s, DetectionSettings set, List<Hit> hits) {
        if (!set.on(Rule.R09) || s.watchList().isEmpty()) return;
        Map<String, WatchEntry> watch = new LinkedHashMap<>();
        for (WatchEntry w : s.watchList()) watch.putIfAbsent(Names.normalize(w.name()), w);
        for (Customer u : s.customers().values()) {
            List<Contract> own = s.contracts().values().stream().filter(c -> c.customerId() == u.id())
                    .sorted((a, b) -> Long.compare(a.id(), b.id())).toList();
            if (own.isEmpty()) continue;
            Set<Long> ownIds = own.stream().map(Contract::id).collect(Collectors.toSet());
            List<Txn> matched = s.txns().stream().filter(t -> ownIds.contains(t.contractId())
                    && watch.containsKey(Names.normalize(t.counterparty()))).toList();
            WatchEntry entry = watch.get(Names.normalize(u.name()));
            if (entry == null && matched.isEmpty()) continue;
            if (entry == null) entry = watch.get(Names.normalize(matched.getFirst().counterparty()));
            Contract c = matched.isEmpty() ? own.getFirst() : s.contracts().get(matched.getFirst().contractId());
            LocalDate on = matched.isEmpty() ? c.startOn() : matched.getLast().tradeOn();
            hits.add(new Hit(Rule.R09, "U" + u.id(), u.id(), c.id(), ids(matched), sum(matched),
                    "%s 이름이 요주의 명단(%s)과 같습니다. 이름만 비교한 결과라 동일인 확인이 필요합니다.".formatted(entry.name(),
                            entry.reason() == null || entry.reason().isBlank() ? "사유 미기재" : entry.reason()), on));
        }
    }

    /** 여러 고객에 걸치는 R05. snapshot에는 같은 업체로 나간 보험금 거래와 그 계약이 있어야 한다. */
    public static List<Hit> detectByVendor(Snapshot s, DetectionSettings set) {
        if (!set.on(Rule.R05)) return List.of();
        Map<String, List<Txn>> byVendor = s.txns().stream()
                .filter(t -> t.type() == TxnType.CLAIM && t.relation() == Relation.VENDOR)
                .collect(Collectors.groupingBy(t -> Names.normalize(t.counterparty())));
        List<Hit> hits = new ArrayList<>();
        byVendor.forEach((vendor, txns) -> {
            List<Txn> w = bestWindow(txns, VENDOR_WINDOW_DAYS, x -> x.size() >= set.threshold(Rule.R05));
            if (w == null) return;
            long contracts = w.stream().map(Txn::contractId).distinct().count();
            hits.add(hit(Rule.R05, "V" + vendor, s.contracts().get(w.getLast().contractId()), w, sum(w),
                    "90일 안에 보험금 %d건, %s이 %s 한 곳으로 지급됐습니다. 관련 계약은 %d건입니다.".formatted(w.size(),
                            Won.format(sum(w)), w.getFirst().counterparty(), contracts)));
        });
        return hits;
    }

    /** 기간 안의 연속 구간 가운데 조건을 만족하면서 합계가 가장 큰 것. 합계가 같으면 최근 구간 */
    private static List<Txn> bestWindow(List<Txn> txns, int days, Predicate<List<Txn>> condition) {
        List<Txn> best = null;
        for (int from = 0, to = 0; to < txns.size(); to++) {
            while (DAYS.between(txns.get(from).tradeOn(), txns.get(to).tradeOn()) >= days) from++;
            List<Txn> w = txns.subList(from, to + 1);
            if (condition.test(w) && (best == null || sum(w) >= sum(best))) best = w;
        }
        return best;
    }

    private static Txn lastBefore(List<Txn> txns, LocalDate on, Predicate<Txn> filter) {
        return txns.stream().filter(t -> !t.tradeOn().isAfter(on)).filter(filter).reduce((a, b) -> b).orElse(null);
    }

    private static Hit hit(Rule rule, String key, Contract c, List<Txn> txns, long amount, String reason) {
        return new Hit(rule, key, c.customerId(), c.id(), ids(txns), amount, reason, txns.getLast().tradeOn());
    }

    private static Set<Long> ids(Collection<Txn> txns) {
        return txns.stream().map(Txn::id).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static long sum(Collection<Txn> txns) { return txns.stream().mapToLong(Txn::amount).sum(); }
}
