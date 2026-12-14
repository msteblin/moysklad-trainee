package io.github.msteblin.Marketplace.entity.customer;

import io.github.msteblin.Marketplace.entity.PageResponse;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerCreationDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerUpdateDTO;
import io.github.msteblin.Marketplace.exception.BadRequestException;
import io.github.msteblin.Marketplace.exception.NotFoundException;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

import static io.github.msteblin.Marketplace.entity.PageResponse.MAX_PAGE_SIZE;

@Service
@Slf4j
@RequiredArgsConstructor
public class CustomerService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "id");
    @Autowired
    private final CustomerRepository customerRepository;

    @Autowired
    private final AccountRepository accountRepository;

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "create"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "create"})
    @Transactional
    public CustomerDTO createCustomer(CustomerCreationDTO customerCreationDTO) {
        Account account = accountRepository.findById(customerCreationDTO.accountId())
                .orElseThrow(() -> new NotFoundException("account id=" + customerCreationDTO.accountId()));
        Customer customer = new Customer(account, customerCreationDTO.name());
        Customer savedCustomer = customerRepository.save(customer);
        log.debug("Customer: {}, saved customer: {}", customer, savedCustomer);
        log.info("Created customer, id={}", savedCustomer.getId());
        return CustomerDTO.fromCustomer(savedCustomer);
    }

    @Transactional
    public CustomerDTO updateCustomer(UUID id, CustomerUpdateDTO dto) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("customer id=" + id));
        customer.setName(dto.name().trim());
        log.debug("Updated customer: {}", customer);
        log.info("Updated customer, id={}", customer.getId());
        return CustomerDTO.fromCustomer(customer);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "get"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "get"})
    @Transactional(readOnly = true)
    public CustomerDTO getCustomer(UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("customer id=" + id));
        log.debug("Customer: {}", customer);
        log.info("Returning customer, id={}", customer.getId());
        return CustomerDTO.fromCustomer(customer);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "delete"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "delete"})
    @Transactional
    public void deleteCustomer(UUID id) {
        log.info("Deleting customer, id={}", id);
        customerRepository.deleteById(id);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "getPageable"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "customer", "operation", "getPageable"})
    @Transactional(readOnly = true)
    public PageResponse<CustomerDTO> getCustomers(String name, Pageable pageable) {
        if (pageable.getPageNumber() < 0) {
            throw new BadRequestException("Page must be >= 0");
        }
        if (pageable.getPageSize() < 1 || pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new BadRequestException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }

        for (Sort.Order order : pageable.getSort()) {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new BadRequestException("Invalid sort field. Allowed fields: " + ALLOWED_SORT_FIELDS);
            }
        }
        Page<Customer> page = (name != null && !name.isBlank())
                ? customerRepository.findByNameContainingIgnoreCase(name.trim(), pageable)
                : customerRepository.findAll(pageable);
        return PageResponse.from(page.map(CustomerDTO::fromCustomer));
    }
}
