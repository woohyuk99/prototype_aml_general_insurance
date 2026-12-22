package com.prototype.aml.core.detection;

import java.time.LocalDate;
import java.util.Set;

/**
 * 탐지 결과 한 건.
 *
 * @param groupKey 같은 의심거래로 묶는 단위. 거래, 계약, 고객, 업체 중 하나
 */
public record Hit(Rule rule, String groupKey, long customerId, long contractId, Set<Long> txnIds, long amount,
                  String reason, LocalDate tradeOn) { }
