package com.able.aml.setting;

import com.able.aml.core.detection.Rule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleSettingRepository extends JpaRepository<RuleSettingEntity, Rule> { }
