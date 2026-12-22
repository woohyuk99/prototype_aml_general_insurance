package com.prototype.aml.txn;

import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.TxnType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TxnRepository extends JpaRepository<TxnEntity, Long> {
    List<TxnEntity> findByContractIdIn(Collection<Long> contractIds);

    Page<TxnEntity> findByContractId(Long contractId, Pageable pageable);

    List<TxnEntity> findByTypeAndRelationAndCounterpartyKeyIn(TxnType type, Relation relation, Collection<String> keys);

    List<TxnEntity> findByCashTrueAndTradeOnBetween(LocalDate from, LocalDate to);

    @Query("select distinct t.counterpartyKey from TxnEntity t where t.type = :type and t.relation = :relation")
    List<String> findCounterpartyKeys(@Param("type") TxnType type, @Param("relation") Relation relation);
}
