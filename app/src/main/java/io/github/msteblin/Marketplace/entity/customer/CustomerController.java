package io.github.msteblin.Marketplace.entity.customer;

import io.github.msteblin.Marketplace.entity.PageResponse;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerCreationDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerUpdateDTO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/customers")
@SuppressWarnings("unused")
public class CustomerController {
    @Autowired
    private CustomerService customerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDTO createSeller(
            @Valid @RequestBody CustomerCreationDTO customer
    ) {
        return customerService.createCustomer(customer);
    }

    @PatchMapping("/{id}")
    public CustomerDTO updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerUpdateDTO dto
    ) {
        return customerService.updateCustomer(id, dto);
    }

    @GetMapping("/{id}")
    public CustomerDTO getCustomer(@PathVariable("id") UUID id) {
        return customerService.getCustomer(id);
    }

    @DeleteMapping("/{id}")
    public void deleteCustomer(@PathVariable("id") UUID id) {
        customerService.deleteCustomer(id);
    }

    @GetMapping
    public PageResponse<CustomerDTO> getCustomers(
            @RequestParam(required = false) String name,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return customerService.getCustomers(name, pageable);
    }
}
