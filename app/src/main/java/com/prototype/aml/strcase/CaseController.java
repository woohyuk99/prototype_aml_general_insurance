package com.prototype.aml.strcase;

import com.prototype.aml.strcase.CaseService.CaseDetail;
import com.prototype.aml.strcase.CaseService.CaseSummary;
import com.prototype.aml.strcase.CaseService.Dashboard;
import com.prototype.aml.common.PageResponse;
import com.prototype.aml.core.detection.Stage;
import com.prototype.aml.core.workflow.CaseStatus;
import com.prototype.aml.core.workflow.Proposal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 바꾸는 요청에는 조회할 때 받은 version을 함께 보낸다. */
@RestController
@RequestMapping("/api/cases")
public class CaseController {
    private final CaseService service;

    public CaseController(CaseService service) { this.service = service; }

    public record Versioned(@NotNull Long version) { }

    public record WriteOpinion(@NotNull Long version, @NotNull Set<Integer> checks, @Size(max = 4000) String opinion) { }

    public record Submit(@NotNull Long version, @NotNull Proposal proposal) { }

    public record Reject(@NotNull Long version, @NotBlank @Size(max = 1000) String reason) { }

    public record Reported(@NotNull Long version, @NotBlank @Size(max = 50) String fiuReceiptNo) { }

    @GetMapping
    public PageResponse<CaseSummary> search(@RequestParam(required = false) Set<CaseStatus> status,
                                            @RequestParam(required = false) Stage stage,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int size) {
        Set<CaseStatus> statuses = status == null || status.isEmpty() ? CaseStatus.OPEN : status;
        return service.search(statuses, stage,
                PageResponse.request(page, size, Sort.by(Sort.Order.desc("score"), Sort.Order.asc("id"))));
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard() { return service.dashboard(); }

    @GetMapping("/{id}")
    public CaseDetail get(@PathVariable long id) { return service.get(id); }

    @PostMapping("/{id}/start")
    public CaseDetail start(@PathVariable long id, @Valid @RequestBody Versioned r, Principal actor) {
        return service.start(id, r.version(), actor.getName());
    }

    @PutMapping("/{id}/opinion")
    public CaseDetail write(@PathVariable long id, @Valid @RequestBody WriteOpinion r, Principal actor) {
        return service.write(id, r.version(), r.checks(), r.opinion(), actor.getName());
    }

    @PostMapping("/{id}/submit")
    public CaseDetail submit(@PathVariable long id, @Valid @RequestBody Submit r, Principal actor) {
        return service.submit(id, r.version(), r.proposal(), actor.getName());
    }

    @PostMapping("/{id}/approve")
    public CaseDetail approve(@PathVariable long id, @Valid @RequestBody Versioned r, Principal actor) {
        return service.approve(id, r.version(), actor.getName());
    }

    @PostMapping("/{id}/reject")
    public CaseDetail reject(@PathVariable long id, @Valid @RequestBody Reject r, Principal actor) {
        return service.reject(id, r.version(), r.reason(), actor.getName());
    }

    @PostMapping("/{id}/reported")
    public CaseDetail reported(@PathVariable long id, @Valid @RequestBody Reported r, Principal actor) {
        return service.markReported(id, r.version(), r.fiuReceiptNo(), actor.getName());
    }
}
