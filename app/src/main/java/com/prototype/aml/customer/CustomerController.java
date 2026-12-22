package com.prototype.aml.customer;

import com.prototype.aml.common.PageResponse;
import com.prototype.aml.core.model.CustomerType;
import com.prototype.aml.core.support.Names;
import com.prototype.aml.customer.CustomerService.CustomerView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.Set;
import java.util.function.Function;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService service;

    public CustomerController(CustomerService service) { this.service = service; }

    public record CreateCustomer(@NotBlank @Size(max = 100) String name, @NotNull CustomerType type,
                                 @Min(0) @Max(100) int typeScore, @Min(0) @Max(100) int countryScore,
                                 @Min(0) @Max(100) int channelScore) { }

    public record CompleteCdd(@NotNull Set<String> checkedItems) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerView create(@Valid @RequestBody CreateCustomer r) {
        return service.create(r.name(), r.type(), r.typeScore(), r.countryScore(), r.channelScore());
    }

    @GetMapping
    public PageResponse<CustomerView> search(@RequestParam(defaultValue = "") String name,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.search(Names.normalize(name), PageResponse.request(page, size, Sort.by("id"))),
                Function.identity());
    }

    @GetMapping("/{id}")
    public CustomerView get(@PathVariable long id) { return service.get(id); }

    @PostMapping("/{id}/cdd")
    public CustomerView completeCdd(@PathVariable long id, @Valid @RequestBody CompleteCdd r, Principal actor) {
        return service.completeCdd(id, r.checkedItems(), actor.getName());
    }
}
