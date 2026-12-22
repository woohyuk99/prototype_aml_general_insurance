package com.prototype.aml.core.detection;

import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.model.WatchEntry;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 탐지에 필요한 데이터 묶음. 거래는 날짜, 번호 순으로 정렬해 둔다. */
public record Snapshot(Map<Long, Customer> customers, Map<Long, Contract> contracts, List<Txn> txns,
                       List<WatchEntry> watchList) {

    public static Snapshot of(Collection<Customer> customers, Collection<Contract> contracts, Collection<Txn> txns,
                              Collection<WatchEntry> watchList) {
        return new Snapshot(
                customers.stream().collect(Collectors.toMap(Customer::id, Function.identity())),
                contracts.stream().collect(Collectors.toMap(Contract::id, Function.identity())),
                txns.stream().sorted(Comparator.comparing(Txn::tradeOn).thenComparing(Txn::id)).toList(),
                List.copyOf(watchList));
    }
}
