package io.github.msteblin.Marketplace.customer;

import io.github.msteblin.Marketplace.AbstractIntegrationTest;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.customer.Customer;
import io.github.msteblin.Marketplace.entity.customer.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class CustomerPatchIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    CustomerRepository customerRepository;

    UUID customerId;
    UUID accountId;

    @BeforeEach
    void setup() {
        accountRepository.deleteAll();
        Account account = accountRepository.save(new Account(UUID.randomUUID().toString(), "hash"));
        Customer customer = customerRepository.save(new Customer(account, "Старое имя"));
        accountId = account.getId();
        customerId = customer.getId();
    }

    @Test
    void updatesCustomerNameSuccessfully() throws Exception {
        mockMvc.perform(patch("/customers/{id}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Новое имя"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.account.id").value(accountId.toString()))
                .andExpect(jsonPath("$.name").value("Новое имя"));
        Customer updated = customerRepository.findById(customerId).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Новое имя");
        assertThat(updated.getAccount().getId()).isEqualTo(accountId);
    }

    @Test
    void returnsNotFoundForNonExistentCustomer() throws Exception {
        mockMvc.perform(patch("/customers/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Новое имя"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returnsBadRequestForBlankName() throws Exception {
        mockMvc.perform(patch("/customers/{id}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
        Customer unchanged = customerRepository.findById(customerId).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Старое имя");
    }
}