package com.demat.account.service;

import com.demat.account.dto.DematAccountDTOs.*;
import com.demat.account.entity.DematAccount;
import com.demat.account.entity.DematAccount.AccountStatus;
import com.demat.account.entity.DematAccount.AccountType;
import com.demat.account.entity.DematAccount.KycStatus;
import com.demat.account.exception.AccountAlreadyExistsException;
import com.demat.account.exception.AccountNotFoundException;
import com.demat.account.repository.DematAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DematAccountServiceTest {

    @Mock private DematAccountRepository repository;
    @Mock private RabbitTemplate rabbitTemplate;

    @InjectMocks private DematAccountService service;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "exchange", "demat.account.exchange");
        ReflectionTestUtils.setField(service, "createdKey", "account.created");
        ReflectionTestUtils.setField(service, "updatedKey", "account.updated");
        ReflectionTestUtils.setField(service, "deletedKey", "account.deleted");
    }

    // ─── createAccount ────────────────────────────────────────────────────

    @Test
    @DisplayName("Should create account successfully when PAN is unique")
    void createAccount_success() {
        CreateAccountRequest request = buildCreateRequest("ABCDE1234F");
        when(repository.existsByPanNumber("ABCDE1234F")).thenReturn(false);
        when(repository.save(any(DematAccount.class))).thenAnswer(inv -> {
            DematAccount acc = inv.getArgument(0);
            acc.setKycStatus(KycStatus.PENDING);
            acc.setStatus(AccountStatus.ACTIVE);
            return acc;
        });

        AccountResponse response = service.createAccount(request);

        assertThat(response).isNotNull();
        assertThat(response.getPanNumber()).isEqualTo("ABCDE1234F");
        assertThat(response.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.getKycStatus()).isEqualTo(KycStatus.PENDING);
        verify(repository).save(any(DematAccount.class));
        verify(rabbitTemplate).convertAndSend(anyString(), eq("account.created"), any());
    }

    @Test
    @DisplayName("Should throw AccountAlreadyExistsException when PAN already registered")
    void createAccount_duplicatePan_throws() {
        CreateAccountRequest request = buildCreateRequest("ABCDE1234F");
        when(repository.existsByPanNumber("ABCDE1234F")).thenReturn(true);

        assertThatThrownBy(() -> service.createAccount(request))
                .isInstanceOf(AccountAlreadyExistsException.class)
                .hasMessageContaining("ABCDE1234F");

        verify(repository, never()).save(any());
    }

    // ─── getAccountByAccId ────────────────────────────────────────────────

    @Test
    @DisplayName("Should return account when accId exists")
    void getAccountByAccId_found() {
        DematAccount account = buildAccount("DEMAT001", "CUST001", "ABCDE1234F");
        when(repository.findByAccId("DEMAT001")).thenReturn(Optional.of(account));

        AccountResponse response = service.getAccountByAccId("DEMAT001");

        assertThat(response.getAccId()).isEqualTo("DEMAT001");
        assertThat(response.getCustId()).isEqualTo("CUST001");
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException when accId not found")
    void getAccountByAccId_notFound_throws() {
        when(repository.findByAccId("NOTEXIST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAccountByAccId("NOTEXIST"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ─── updateAccount ────────────────────────────────────────────────────

    @Test
    @DisplayName("Should update mobile and email when provided")
    void updateAccount_success() {
        DematAccount existing = buildAccount("DEMAT001", "CUST001", "ABCDE1234F");
        when(repository.findByAccId("DEMAT001")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateAccountRequest update = new UpdateAccountRequest();
        update.setMobileNumber("9876543210");
        update.setEmail("new@example.com");

        AccountResponse response = service.updateAccount("DEMAT001", update);

        assertThat(response.getMobileNumber()).isEqualTo("9876543210");
        assertThat(response.getEmail()).isEqualTo("new@example.com");
        verify(rabbitTemplate).convertAndSend(anyString(), eq("account.updated"), any());
    }

    // ─── deleteAccount ────────────────────────────────────────────────────

    @Test
    @DisplayName("Should soft-delete account by setting status to CLOSED")
    void deleteAccount_softDelete() {
        DematAccount existing = buildAccount("DEMAT001", "CUST001", "ABCDE1234F");
        when(repository.findByAccId("DEMAT001")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteAccount("DEMAT001");

        assertThat(existing.getStatus()).isEqualTo(AccountStatus.CLOSED);
        verify(repository).save(existing);
        verify(rabbitTemplate).convertAndSend(anyString(), eq("account.deleted"), any());
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException on delete when not found")
    void deleteAccount_notFound_throws() {
        when(repository.findByAccId("GHOST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteAccount("GHOST"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private CreateAccountRequest buildCreateRequest(String pan) {
        CreateAccountRequest req = new CreateAccountRequest();
        req.setCustId("CUST001");
        req.setPanNumber(pan);
        req.setMobileNumber("9123456789");
        req.setEmail("test@example.com");
        req.setAccountType(AccountType.INDIVIDUAL);
        AddressDTO addr = AddressDTO.builder()
                .line1("123 Main St").city("Mumbai").state("Maharashtra")
                .country("India").pinCode("400001").build();
        req.setAddress(addr);
        return req;
    }

    private DematAccount buildAccount(String accId, String custId, String pan) {
        return DematAccount.builder()
                .accId(accId).custId(custId).panNumber(pan)
                .mobileNumber("9123456789").email("test@example.com")
                .accountType(AccountType.INDIVIDUAL)
                .kycStatus(KycStatus.PENDING)
                .status(AccountStatus.ACTIVE)
                .build();
    }
}
