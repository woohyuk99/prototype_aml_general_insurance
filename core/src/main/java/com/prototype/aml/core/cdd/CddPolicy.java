package com.prototype.aml.core.cdd;

import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.ContractForm;
import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.CustomerType;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.core.risk.RiskGrade;
import com.prototype.aml.core.support.AmlException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 고객확인 판정.
 * <ul>
 *   <li>만기환급금이 없는 보험계약은 면제: 감독규정 제21조 제4호</li>
 *   <li>중도해지 환급금이 있으면 면제하지 않음: 금융위원회 법령해석</li>
 *   <li>타인을 위한 보험은 지급·청구 때 확인 가능: 감독규정 제23조</li>
 * </ul>
 */
public final class CddPolicy {
    private CddPolicy() { }

    public static CddTiming timing(boolean maturityRefund, boolean surrenderRefund, ContractForm form) {
        if (!maturityRefund && !surrenderRefund) return CddTiming.EXEMPT;
        return form == ContractForm.SELF ? CddTiming.BEFORE_CONTRACT : CddTiming.AT_PAYOUT;
    }

    public static CddTiming timing(Contract c) {
        return timing(c.maturityRefund(), c.surrenderRefund(), c.form());
    }

    public static void checkContract(CddTiming timing, Customer customer) {
        if (timing == CddTiming.BEFORE_CONTRACT && customer.lastCddOn() == null) {
            throw AmlException.violation("계약자 고객확인을 마쳐야 계약을 등록할 수 있습니다.");
        }
    }

    public static void checkPayout(TxnType type, Contract contract, Customer holder, boolean beneficiaryVerified) {
        if (!type.isPayout()) return;
        CddTiming timing = timing(contract);
        if (timing == CddTiming.BEFORE_CONTRACT && holder.lastCddOn() == null) {
            throw AmlException.violation("계약자 고객확인을 마치지 않아 지급할 수 없습니다.");
        }
        if (timing == CddTiming.AT_PAYOUT && !beneficiaryVerified) {
            throw AmlException.violation("타인을 위한 보험은 지급 전에 수익자 고객확인을 마쳐야 합니다.");
        }
    }

    public static List<String> requiredItems(CustomerType type, RiskGrade grade) {
        List<String> items = new ArrayList<>(List.of("실명확인증표와 이름 대조", "주소와 연락처 확인"));
        if (type == CustomerType.CORPORATION) items.add("실제소유자 확인");
        if (grade == RiskGrade.HIGH) items.addAll(List.of("거래 목적 확인", "자금 출처 확인"));
        return List.copyOf(items);
    }

    /** @return 다음 확인일. 아직 확인한 적이 없으면 null */
    public static LocalDate nextDueOn(LocalDate lastCddOn, RiskGrade grade) {
        return lastCddOn == null ? null : lastCddOn.plusYears(grade.cddCycleYears());
    }
}
