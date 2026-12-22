package com.prototype.aml.core.workflow;

import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.support.AmlException;
import java.util.Set;

/** 의심거래 건의 상태 전이와 결재 조건 */
public final class CaseWorkflow {
    public static final int MIN_OPINION_LENGTH = 10;

    private CaseWorkflow() { }

    /** @param proposal 담당자가 올린 결재 종류. APPROVE일 때만 쓴다. */
    public static CaseStatus next(CaseStatus from, CaseAction action, Proposal proposal) {
        CaseStatus to = switch (action) {
            case START -> from == CaseStatus.NEW ? CaseStatus.INVESTIGATING : null;
            case SUBMIT -> from == CaseStatus.INVESTIGATING ? CaseStatus.WAITING_APPROVAL : null;
            case APPROVE -> from != CaseStatus.WAITING_APPROVAL ? null
                    : proposal == Proposal.EXCLUDE ? CaseStatus.EXCLUDED : CaseStatus.REPORT_DECIDED;
            case REJECT -> from == CaseStatus.WAITING_APPROVAL ? CaseStatus.INVESTIGATING : null;
            case MARK_REPORTED -> from == CaseStatus.REPORT_DECIDED ? CaseStatus.REPORTED : null;
        };
        if (to == null) {
            throw AmlException.conflict("'%s' 상태에서는 '%s' 처리를 할 수 없습니다.".formatted(from.label(), action.label()));
        }
        return to;
    }

    public static void checkInvestigated(Rule rule, Set<Integer> checked, String opinion) {
        for (int i = 0; i < rule.checks().size(); i++) {
            if (!checked.contains(i)) throw AmlException.violation("확인 항목을 모두 마쳐야 합니다: " + rule.checks().get(i));
        }
        if (opinion == null || opinion.strip().length() < MIN_OPINION_LENGTH) {
            throw AmlException.violation("조사 의견을 " + MIN_OPINION_LENGTH + "자 이상 적어야 합니다.");
        }
    }

    public static void checkApprover(String requestedBy, String approver, boolean allowSelfApproval) {
        if (!allowSelfApproval && approver.equals(requestedBy)) {
            throw AmlException.violation("본인이 요청한 건은 결재할 수 없습니다.");
        }
    }
}
