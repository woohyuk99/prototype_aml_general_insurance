package com.prototype.aml.setting;

import com.prototype.aml.core.detection.Rule;
import com.prototype.aml.core.risk.RiskWeights;
import com.prototype.aml.detection.RescanService;
import com.prototype.aml.setting.SettingService.RuleView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 조회는 로그인한 모두, 변경은 ADMIN만 한다. 기준을 바꾼 뒤에는 rescan을 불러 전체를 다시 점검한다. */
@RestController
@RequestMapping("/api/settings")
public class SettingController {
    private final SettingService service;
    private final RescanService rescan;

    public SettingController(SettingService service, RescanService rescan) {
        this.service = service;
        this.rescan = rescan;
    }

    public record ChangeRule(@Min(0) @Max(1_000_000) int threshold, @NotNull Boolean enabled) { }

    public record HolidayBody(@NotNull LocalDate holidayOn, @NotBlank @Size(max = 50) String name) { }

    public record AddWatch(@NotBlank @Size(max = 100) String name, @Size(max = 200) String reason) { }

    public record WatchView(long id, String name, String reason) { }

    public record RescanResult(int newCases) { }

    @GetMapping("/rules")
    public List<RuleView> rules() { return service.ruleViews(); }

    @PutMapping("/rules/{rule}")
    public RuleView changeRule(@PathVariable Rule rule, @Valid @RequestBody ChangeRule r) {
        return service.changeRule(rule, r.threshold(), r.enabled());
    }

    @GetMapping("/risk-weights")
    public RiskWeights weights() { return service.weights(); }

    @PutMapping("/risk-weights")
    public RiskWeights changeWeights(@RequestBody RiskWeights r) { return service.changeWeights(r); }

    @GetMapping("/holidays")
    public List<HolidayBody> holidays() {
        return service.holidayList().stream().map(h -> new HolidayBody(h.getHolidayOn(), h.getName())).toList();
    }

    @PutMapping("/holidays")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void putHoliday(@Valid @RequestBody HolidayBody r) { service.putHoliday(r.holidayOn(), r.name()); }

    @DeleteMapping("/holidays/{on}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeHoliday(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate on) {
        service.removeHoliday(on);
    }

    @GetMapping("/watch-list")
    public List<WatchView> watchList() {
        return service.watchEntries().stream().map(w -> new WatchView(w.getId(), w.getName(), w.getReason())).toList();
    }

    @PostMapping("/watch-list")
    @ResponseStatus(HttpStatus.CREATED)
    public WatchView addWatch(@Valid @RequestBody AddWatch r) {
        WatchEntryEntity w = service.addWatch(r.name(), r.reason());
        return new WatchView(w.getId(), w.getName(), w.getReason());
    }

    @DeleteMapping("/watch-list/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWatch(@PathVariable long id) { service.removeWatch(id); }

    /** 결과는 건수만 돌려준다. ADMIN은 의심거래 내용을 볼 수 없다. */
    @PostMapping("/rescan")
    public RescanResult rescan() { return new RescanResult(rescan.rescan()); }
}
