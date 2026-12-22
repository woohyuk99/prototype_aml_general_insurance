package com.prototype.aml.core.detection;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public record DetectionSettings(Map<Rule, Integer> thresholds, Set<Rule> enabled) {

    public static DetectionSettings defaults() {
        Map<Rule, Integer> t = new EnumMap<>(Rule.class);
        for (Rule r : Rule.values()) t.put(r, r.defaultThreshold());
        return new DetectionSettings(t, EnumSet.allOf(Rule.class));
    }

    int threshold(Rule rule) { return thresholds.getOrDefault(rule, rule.defaultThreshold()); }

    /** 만원 단위 기준값을 원으로 바꾼다. */
    long won(Rule rule) { return threshold(rule) * 10_000L; }

    boolean on(Rule rule) { return enabled.contains(rule); }
}
