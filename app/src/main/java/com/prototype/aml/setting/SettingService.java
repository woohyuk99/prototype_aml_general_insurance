package com.prototype.aml.setting;

import com.prototype.aml.core.detection.DetectionSettings;
import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.model.WatchEntry;
import com.prototype.aml.core.risk.RiskWeights;
import com.prototype.aml.core.support.AmlException;
import com.prototype.aml.core.support.Names;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SettingService {
    private final RuleSettingRepository rules;
    private final RiskWeightRepository weights;
    private final HolidayRepository holidays;
    private final WatchEntryRepository watch;

    public SettingService(RuleSettingRepository rules, RiskWeightRepository weights, HolidayRepository holidays,
                          WatchEntryRepository watch) {
        this.rules = rules;
        this.weights = weights;
        this.holidays = holidays;
        this.watch = watch;
    }

    public record RuleView(Rule rule, String title, int threshold, String unit, boolean enabled) {
        static RuleView of(RuleSettingEntity e) {
            return new RuleView(e.getRule(), e.getRule().title(), e.getThreshold(), e.getRule().unit(), e.isEnabled());
        }
    }

    public DetectionSettings detection() {
        Map<Rule, Integer> thresholds = new EnumMap<>(Rule.class);
        Set<Rule> enabled = EnumSet.noneOf(Rule.class);
        for (RuleSettingEntity e : rules.findAll()) {
            thresholds.put(e.getRule(), e.getThreshold());
            if (e.isEnabled()) enabled.add(e.getRule());
        }
        return new DetectionSettings(thresholds, enabled);
    }

    public RiskWeights weights() {
        return weights.findById(RiskWeightEntity.ID).map(RiskWeightEntity::toModel).orElse(RiskWeights.DEFAULT);
    }

    public Set<LocalDate> holidays() {
        return holidays.findAll().stream().map(HolidayEntity::getHolidayOn).collect(Collectors.toSet());
    }

    public List<WatchEntry> watchList() {
        return watch.findAll().stream().map(w -> new WatchEntry(w.getName(), w.getReason())).toList();
    }

    public List<RuleView> ruleViews() {
        return rules.findAll().stream().map(RuleView::of).sorted(Comparator.comparing(RuleView::rule)).toList();
    }

    @Transactional
    public RuleView changeRule(Rule rule, int threshold, boolean enabled) {
        RuleSettingEntity e = rules.findById(rule).orElseThrow(() -> AmlException.notFound("탐지 기준"));
        e.change(threshold, enabled);
        return RuleView.of(e);
    }

    @Transactional
    public RiskWeights changeWeights(RiskWeights w) {
        weights.findById(RiskWeightEntity.ID).orElseThrow(() -> AmlException.notFound("가중치")).change(w);
        return w;
    }

    public List<HolidayEntity> holidayList() {
        return holidays.findAll().stream().sorted(Comparator.comparing(HolidayEntity::getHolidayOn)).toList();
    }

    @Transactional
    public void putHoliday(LocalDate on, String name) { holidays.save(new HolidayEntity(on, name)); }

    @Transactional
    public void removeHoliday(LocalDate on) { holidays.deleteById(on); }

    public List<WatchEntryEntity> watchEntries() { return watch.findAll(); }

    @Transactional
    public WatchEntryEntity addWatch(String name, String reason) {
        if (Names.normalize(name).isEmpty()) throw AmlException.violation("이름을 확인하세요.");
        return watch.save(new WatchEntryEntity(name, reason));
    }

    @Transactional
    public void removeWatch(long id) { watch.deleteById(id); }
}
