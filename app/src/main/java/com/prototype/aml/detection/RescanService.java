package com.prototype.aml.detection;

import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.customer.CustomerEntity;
import com.prototype.aml.customer.CustomerRepository;
import com.prototype.aml.txn.TxnRepository;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 기준이나 명단을 바꾼 뒤 전체를 다시 점검한다. 고객 한 명, 업체 한 곳마다 트랜잭션을 나눠 잠금을 짧게 잡는다. */
@Service
public class RescanService {
    private static final int PAGE = 500;

    private final DetectionService detection;
    private final CustomerRepository customers;
    private final TxnRepository txns;
    private final TransactionTemplate tx;

    public RescanService(DetectionService detection, CustomerRepository customers, TxnRepository txns,
                         PlatformTransactionManager manager) {
        this.detection = detection;
        this.customers = customers;
        this.txns = txns;
        this.tx = new TransactionTemplate(manager);
    }

    /** @return 새로 만든 건 수 */
    public int rescan() {
        int created = 0;
        Page<CustomerEntity> page;
        int number = 0;
        do {
            page = customers.findAll(PageRequest.of(number++, PAGE, Sort.by("id")));
            for (CustomerEntity c : page.getContent()) created += run(Set.of(c.getId()), Set.of());
        } while (page.hasNext());
        for (String key : txns.findCounterpartyKeys(TxnType.CLAIM, Relation.VENDOR)) created += run(Set.of(), Set.of(key));
        return created;
    }

    private int run(Set<Long> customerIds, Set<String> vendorKeys) {
        Integer count = tx.execute(status -> {
            detection.lock(customerIds, vendorKeys);
            return detection.detect(customerIds, vendorKeys).size();
        });
        return count == null ? 0 : count;
    }
}
