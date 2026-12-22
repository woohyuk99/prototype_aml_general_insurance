package com.prototype.aml.core.model;

import java.time.LocalDate;

/** @param amount 원 단위. 계약자·수익자 변경은 0 */
public record Txn(long id, long contractId, TxnType type, LocalDate tradeOn, long amount,
                  String counterparty, Relation relation, boolean cash) { }
