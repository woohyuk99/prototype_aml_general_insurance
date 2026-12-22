package com.prototype.aml.core.ctr;

import com.prototype.aml.core.model.Txn;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/** 고객, 날짜별로 받은 현금과 지급한 현금을 각각 더한다(특정금융정보법 제4조의2). */
public final class CtrAggregator {
    private CtrAggregator() { }

    private record Key(long customerId, LocalDate on, CashDirection direction) { }

    public static List<CtrLine> aggregate(Collection<Txn> txns, ToLongFunction<Txn> customerOf) {
        return txns.stream().filter(t -> t.cash() && t.amount() > 0)
                .collect(Collectors.groupingBy(t -> new Key(customerOf.applyAsLong(t), t.tradeOn(),
                        t.type().isPayout() ? CashDirection.PAID : CashDirection.RECEIVED)))
                .entrySet().stream()
                .map(e -> new CtrLine(e.getKey().customerId(), e.getKey().on(), e.getKey().direction(),
                        e.getValue().stream().mapToLong(Txn::amount).sum(), e.getValue().stream().map(Txn::id).sorted().toList()))
                .sorted(Comparator.comparingLong(CtrLine::total).reversed().thenComparing(CtrLine::tradeOn)
                        .thenComparing(CtrLine::customerId))
                .toList();
    }
}
