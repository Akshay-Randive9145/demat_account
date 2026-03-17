package com.demat.account.controller;

import com.demat.account.dto.DematAccountDTOs.*;
import com.demat.account.entity.DematAccount.AccountStatus;
import com.demat.account.entity.DematAccount.AccountType;
import com.demat.account.entity.DematAccount.KycStatus;
import com.demat.account.service.DematAccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DematAccountController.class)
class DematAccountControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean DematAccountService service;

    @Test
    @DisplayName("POST /demat/accounts — should create account for ROLE_USER")
    @WithMockUser(roles = "USER")
    void createAccount_returns201() throws Exception {
        CreateAccountRequest req = buildCreateRequest("ABCDE1234F");
        AccountResponse resp = buildResponse("DEMAT001", "CUST001", "ABCDE1234F");

        when(service.createAccount(any())).thenReturn(resp);

        mockMvc.perform(post("/demat/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accId").value("DEMAT001"))
                .andExpect(jsonPath("$.data.panNumber").value("ABCDE1234F"));
    }

    @Test
    @DisplayName("GET /demat/accounts/{accId} — should return 200 for ROLE_USER")
    @WithMockUser(roles = "USER")
    void getAccount_returns200() throws Exception {
        when(service.getAccountByAccId("DEMAT001")).thenReturn(
                buildResponse("DEMAT001", "CUST001", "ABCDE1234F"));

        mockMvc.perform(get("/demat/accounts/DEMAT001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accId").value("DEMAT001"));
    }

    @Test
    @DisplayName("DELETE /demat/accounts/{accId} — should return 403 for ROLE_USER")
    @WithMockUser(roles = "USER")
    void deleteAccount_forbiddenForUser() throws Exception {
        mockMvc.perform(delete("/demat/accounts/DEMAT001").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /demat/accounts/{accId} — should return 200 for ROLE_ADMIN")
    @WithMockUser(roles = "ADMIN")
    void deleteAccount_successForAdmin() throws Exception {
        mockMvc.perform(delete("/demat/accounts/DEMAT001").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Account closed successfully"));
    }

    @Test
    @DisplayName("POST /demat/accounts — should return 400 on invalid PAN")
    @WithMockUser(roles = "USER")
    void createAccount_invalidPan_returns400() throws Exception {
        CreateAccountRequest req = buildCreateRequest("INVALID");

        mockMvc.perform(post("/demat/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /demat/accounts/{accId} — should return 401 when unauthenticated")
    void getAccount_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/demat/accounts/DEMAT001"))
                .andExpect(status().isUnauthorized());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────

    private CreateAccountRequest buildCreateRequest(String pan) {
        CreateAccountRequest req = new CreateAccountRequest();
        req.setCustId("CUST001");
        req.setPanNumber(pan);
        req.setMobileNumber("9123456789");
        req.setEmail("test@example.com");
        req.setAccountType(AccountType.INDIVIDUAL);
        req.setAddress(AddressDTO.builder()
                .line1("123 Main St").city("Mumbai")
                .state("Maharashtra").country("India").pinCode("400001").build());
        return req;
    }

    private AccountResponse buildResponse(String accId, String custId, String pan) {
        return AccountResponse.builder()
                .accId(accId).custId(custId).panNumber(pan)
                .mobileNumber("9123456789").email("test@example.com")
                .accountType(AccountType.INDIVIDUAL)
                .status(AccountStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
