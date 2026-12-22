package com.prototype.aml.txn;

import com.prototype.aml.common.PageResponse;
import com.prototype.aml.core.model.Relation;
import com.prototype.aml.core.model.Txn;
import com.prototype.aml.core.model.TxnType;
import com.prototype.aml.txn.TxnService.NewTxn;
import com.prototype.aml.txn.TxnService.Registered;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TxnController {
    private final TxnService service;

    public TxnController(TxnService service) { this.service = service; }

    public record CreateTxn(@NotBlank String policyNo, @NotNull TxnType type, @NotNull LocalDate tradeOn,
                            @Min(0) @Max(9_999_999_999_999L) long amount, @NotBlank @Size(max = 100) String counterparty,
                            @NotNull Relation relation, boolean cash, @Size(max = 50) String branch,
                            boolean beneficiaryVerified) {
        NewTxn toCommand() {
            return new NewTxn(policyNo.strip(), type, tradeOn, amount, counterparty, relation, cash, branch, beneficiaryVerified);
        }
    }

    public record CreateTxns(@NotEmpty @Size(max = 500) List<@Valid @NotNull CreateTxn> transactions) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Registered create(@Valid @RequestBody CreateTxn r, Principal actor) {
        return service.register(List.of(r.toCommand()), actor.getName());
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public Registered createAll(@Valid @RequestBody CreateTxns r, Principal actor) {
        return service.register(r.transactions().stream().map(CreateTxn::toCommand).toList(), actor.getName());
    }

    @GetMapping
    public PageResponse<Txn> byContract(@RequestParam long contractId, @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.byContract(contractId,
                PageResponse.request(page, size, Sort.by("tradeOn", "id").descending())), TxnEntity::toModel);
    }
}
