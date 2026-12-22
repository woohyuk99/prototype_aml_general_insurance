package com.prototype.aml.core.risk;

import com.prototype.aml.core.model.Contract;
import com.prototype.aml.core.model.Customer;
import java.util.Collection;

public final class RiskScorer {
    private static final int MIN_PRODUCT_SCORE = 20;

    private RiskScorer() { }

    /** 고객 유형, 국가, 상품, 채널 점수의 가중평균. 상품은 보유 계약 중 가장 높은 점수를 쓴다. */
    public static int score(Customer customer, Collection<Contract> contracts, RiskWeights w) {
        int product = contracts.stream().filter(c -> c.customerId() == customer.id())
                .mapToInt(c -> c.product().riskScore()).max().orElse(MIN_PRODUCT_SCORE);
        product = Math.max(product, MIN_PRODUCT_SCORE);
        double total = customer.typeScore() * w.customerType() + customer.countryScore() * w.country()
                + product * w.product() + customer.channelScore() * w.channel();
        return (int) Math.round(total / w.sum());
    }
}
