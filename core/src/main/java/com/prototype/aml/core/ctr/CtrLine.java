package com.prototype.aml.core.ctr;

import java.time.LocalDate;
import java.util.List;

public record CtrLine(long customerId, LocalDate tradeOn, CashDirection direction, long total, List<Long> txnIds) {
    public static final long LIMIT = 10_000_000L;
    public static final int REPORT_DAYS = 30;

    public boolean reportable() { return total >= LIMIT; }

    public LocalDate dueOn() { return tradeOn.plusDays(REPORT_DAYS); }
}
