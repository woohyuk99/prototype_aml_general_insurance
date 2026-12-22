package com.prototype.aml.core.model;

import java.time.LocalDate;

/** @param routeScore 적하보험 항로 위험점수(0~100). 다른 상품은 0 */
public record Contract(long id, long customerId, Product product, LocalDate startOn, boolean maturityRefund,
                       boolean surrenderRefund, ContractForm form, int routeScore) { }
