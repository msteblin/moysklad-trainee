package io.github.msteblin.Marketplace.customer;

import io.github.msteblin.Marketplace.entity.account.dto.AccountDTO;
import io.github.msteblin.Marketplace.entity.customer.CustomerController;
import io.github.msteblin.Marketplace.entity.customer.CustomerService;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerCreationDTO;
import io.github.msteblin.Marketplace.entity.customer.dto.CustomerDTO;
import io.github.msteblin.Marketplace.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
public class CustomerControllerWebMvcTest {
    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockitoBean
    CustomerService customerService;

    @Test
    void createCustomer_validRequest_returns201AndCustomerDto() throws Exception {
        UUID accountId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CustomerCreationDTO request = new CustomerCreationDTO(accountId, "Иван");
        CustomerDTO response = new CustomerDTO(customerId, new AccountDTO(accountId, "test"), "Иван");

        when(customerService.createCustomer(any(CustomerCreationDTO.class))).thenReturn(response);

        mockMvc.perform(post("/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.account.id").value(accountId.toString()))
                .andExpect(jsonPath("$.name").value("Иван"));

        ArgumentCaptor<CustomerCreationDTO> captor = ArgumentCaptor.forClass(CustomerCreationDTO.class);
        verify(customerService).createCustomer(captor.capture());
        assertThat(captor.getValue().accountId()).isEqualTo(accountId);
        assertThat(captor.getValue().name()).isEqualTo("Иван");
    }

    @Test
    void createCustomer_invalidFields_returns400ValidationFormatAndSkipsService() throws Exception {
        mockMvc.perform(post("/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "accountId": null, "name": "   " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad request"))
                .andExpect(jsonPath("$.explanation").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItems("accountId", "name")));

        verifyNoInteractions(customerService);
    }

    @Test
    void createCustomer_malformedJson_returns400ErrorFormatAndSkipsService() throws Exception {
        mockMvc.perform(post("/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "accountId": "not-closed
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid JSON"))
                .andExpect(jsonPath("$.explanation").isNotEmpty());

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomer_existingId_returns200AndCustomerDto() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        CustomerDTO response = new CustomerDTO(customerId, new AccountDTO(accountId, "test"), "Мария");
        when(customerService.getCustomer(customerId)).thenReturn(response);
        mockMvc.perform(get("/customers/{id}", customerId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.account.id").value(accountId.toString()))
                .andExpect(jsonPath("$.name").value("Мария"));
        verify(customerService).getCustomer(customerId);
    }

    @Test
    void getCustomer_notFound_returns404ErrorResponse() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(customerService.getCustomer(missingId))
                .thenThrow(new NotFoundException("Customer not found: " + missingId));
        mockMvc.perform(get("/customers/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not found"))
                .andExpect(jsonPath("$.explanation").isNotEmpty());
        verify(customerService).getCustomer(missingId);
    }

    @Test
    void getCustomer_invalidUuidPathVariable_returns400Not500AndSkipsService() throws Exception {
        mockMvc.perform(get("/customers/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid parameter"))
                .andExpect(jsonPath("$.explanation").isNotEmpty());
        verifyNoInteractions(customerService);
    }
}
