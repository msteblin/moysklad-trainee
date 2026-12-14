package io.github.msteblin.Marketplace.entity.customer;

import io.github.msteblin.Marketplace.entity.customer.dto.CustomerCreationDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerDTO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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

    @GetMapping("/{id}")
    public CustomerDTO getCustomer(@PathVariable("id") UUID id) {
        return customerService.getCustomer(id);
    }

    @DeleteMapping("/{id}")
    public void deleteCustomer(@PathVariable("id") UUID id) {
        customerService.deleteCustomer(id);
    }
}
