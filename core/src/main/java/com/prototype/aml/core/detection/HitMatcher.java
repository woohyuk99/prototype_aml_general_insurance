package com.prototype.aml.core.detection;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** 새 탐지 결과를 기존 건에 붙일지, 새 건으로 만들지 정한다. */
public final class HitMatcher {
    private HitMatcher() { }

    /** 같은 기준과 같은 묶음으로 이미 만들어진 건 */
    public record Existing(long caseId, boolean open, Set<Long> txnIds) { }

    public sealed interface Decision {
        record Attach(long caseId, Set<Long> newTxnIds) implements Decision { }

        /** @param round 같은 묶음에서 몇 번째 건인지. DB 유일 제약에 쓴다. */
        record Create(int round) implements Decision { }

        record Ignore() implements Decision { }
    }

    public static Decision decide(Hit hit, Collection<Existing> same) {
        Optional<Existing> open = same.stream().filter(Existing::open).min(Comparator.comparing(Existing::caseId));
        if (open.isPresent()) {
            Set<Long> added = new HashSet<>(hit.txnIds());
            added.removeAll(open.get().txnIds());
            return added.isEmpty() ? new Decision.Ignore() : new Decision.Attach(open.get().caseId(), added);
        }
        Set<Long> covered = new HashSet<>();
        same.forEach(e -> covered.addAll(e.txnIds()));
        if (!same.isEmpty() && covered.containsAll(hit.txnIds())) return new Decision.Ignore();
        return new Decision.Create(same.size());
    }
}
