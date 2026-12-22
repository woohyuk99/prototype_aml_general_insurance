package com.prototype.aml.strcase;

import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.workflow.CaseStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaseRepository extends JpaRepository<CaseEntity, Long> {
    List<CaseEntity> findByRuleAndGroupKey(Rule rule, String groupKey);

    Page<CaseEntity> findByStatusInAndRuleIn(Collection<CaseStatus> statuses, Collection<Rule> rules, Pageable pageable);

    List<CaseEntity> findByStatus(CaseStatus status);

    @Query("""
            select new com.prototype.aml.strcase.RuleTotal(c.rule, count(c), sum(c.amount))
            from CaseEntity c where c.status in :statuses group by c.rule""")
    List<RuleTotal> totalsByRule(@Param("statuses") Collection<CaseStatus> statuses);
}
