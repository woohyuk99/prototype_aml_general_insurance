package com.prototype.aml.ctr;

import com.prototype.aml.core.ctr.CashDirection;
import com.prototype.aml.ctr.CtrService.CtrView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ctr")
public class CtrController {
    private final CtrService service;

    public CtrController(CtrService service) { this.service = service; }

    public record MarkReported(@NotNull Long customerId, @NotNull LocalDate tradeOn, @NotNull CashDirection direction,
                               @NotNull Long total) { }

    @GetMapping
    public List<CtrView> list(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(from, to);
    }

    @PostMapping("/reports")
    public CtrView markReported(@Valid @RequestBody MarkReported r, Principal actor) {
        return service.markReported(r.customerId(), r.tradeOn(), r.direction(), r.total(), actor.getName());
    }
}
