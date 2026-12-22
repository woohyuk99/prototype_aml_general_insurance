package com.prototype.aml.contract;

import com.prototype.aml.contract.ContractService.ContractView;
import com.prototype.aml.contract.ContractService.Created;
import com.prototype.aml.contract.ContractService.NewContract;
import com.prototype.aml.core.cdd.CddPolicy;
import com.prototype.aml.core.cdd.CddTiming;
import com.prototype.aml.core.model.ContractForm;
import com.prototype.aml.core.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {
    private final ContractService service;

    public ContractController(ContractService service) { this.service = service; }

    public record CreateContract(@NotBlank @Size(max = 40) String policyNo, @NotNull Long customerId, @NotNull Product product,
                                 @NotNull LocalDate startOn, @NotNull Boolean maturityRefund, @NotNull Boolean surrenderRefund,
                                 @NotNull ContractForm form, @Size(max = 100) String beneficiary,
                                 @Min(0) @Max(100) int routeScore) { }

    public record Judgement(CddTiming timing, String label) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Created create(@Valid @RequestBody CreateContract r) {
        return service.create(new NewContract(r.policyNo(), r.customerId(), r.product(), r.startOn(), r.maturityRefund(),
                r.surrenderRefund(), r.form(), r.beneficiary(), r.routeScore()));
    }

    @GetMapping
    public List<ContractView> byCustomer(@RequestParam long customerId) { return service.byCustomer(customerId); }

    /** 계약을 등록하기 전에 고객확인 시점만 미리 판정한다. */
    @GetMapping("/cdd-judgement")
    public Judgement judge(@RequestParam boolean maturityRefund, @RequestParam boolean surrenderRefund,
                           @RequestParam ContractForm form) {
        CddTiming t = CddPolicy.timing(maturityRefund, surrenderRefund, form);
        return new Judgement(t, t.label());
    }
}
