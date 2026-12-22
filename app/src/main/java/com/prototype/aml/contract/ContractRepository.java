package com.prototype.aml.contract;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractRepository extends JpaRepository<ContractEntity, Long> {
    List<ContractEntity> findByCustomerIdIn(Collection<Long> customerIds);

    List<ContractEntity> findByPolicyNoIn(Collection<String> policyNos);

    boolean existsByPolicyNo(String policyNo);
}
