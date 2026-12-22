package com.prototype.aml.core.model;

import java.time.LocalDate;

/** @param lastCddOn 마지막 고객확인일. 아직 안 했으면 null */
public record Customer(long id, String name, CustomerType type, int typeScore, int countryScore,
                       int channelScore, LocalDate lastCddOn) { }
