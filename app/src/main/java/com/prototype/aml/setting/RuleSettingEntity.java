package com.prototype.aml.setting;

import com.prototype.aml.core.detection.Rule;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rule_setting")
public class RuleSettingEntity {
    @Id
    @Enumerated(EnumType.STRING)
    private Rule rule;
    private int threshold;
    private boolean enabled;

    protected RuleSettingEntity() { }

    public void change(int threshold, boolean enabled) {
        this.threshold = threshold;
        this.enabled = enabled;
    }

    public Rule getRule() { return rule; }

    public int getThreshold() { return threshold; }

    public boolean isEnabled() { return enabled; }
}
