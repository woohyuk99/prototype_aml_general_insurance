package com.prototype.aml.setting;

import com.prototype.aml.core.detection.Rule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleSettingRepository extends JpaRepository<RuleSettingEntity, Rule> { }
