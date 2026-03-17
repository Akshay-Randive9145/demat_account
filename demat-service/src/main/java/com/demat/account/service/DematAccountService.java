package com.demat.account.service;

import com.demat.account.dto.DematAccountDTOs.*;
import com.demat.account.entity.DematAccount;
import com.demat.account.entity.DematAccount.*;
import com.demat.account.event.AccountEvents.*;
import com.demat.account.exception.AccountAlreadyExistsException;
import com.demat.account.exception.AccountNotFoundException;
import com.demat.account.repository.DematAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DematAccountService {

    private final DematAccountRepository repository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange}")
    private String exchange;

    @Value("${rabbitmq.routing-keys.created}")
    private String createdKey;

    @Value("${rabbitmq.routing-keys.updated}")
    private String updatedKey;

    @Value("${rabbitmq.routing-keys.deleted}")
    private String deletedKey;

    // ─── Create ───────────────────────────────────────────────────────────

    public AccountResponse createAccount(CreateAccountRequest request) {
        if (repository.existsByPanNumber(request.getPanNumber())) {
            throw new AccountAlreadyExistsException(
                    "Demat account already exists for PAN: " + request.getPanNumber());
        }

        String accId = "DEMAT" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        DematAccount account = DematAccount.builder()
                .accId(accId)
                .custId(request.getCustId())
                .panNumber(request.getPanNumber())
                .mobileNumber(request.getMobileNumber())
                .email(request.getEmail())
                .address(toAddressEntity(request.getAddress()))
                .nomineeDetails(request.getNomineeDetails() != null ? toNomineeEntity(request.getNomineeDetails()) : null)
                .bankDetails(request.getBankDetails() != null ? toBankEntity(request.getBankDetails()) : null)
                .accountType(request.getAccountType())
                .dpId(request.getDpId())
                .kycStatus(KycStatus.PENDING)
                .status(AccountStatus.ACTIVE)
                .createdBy(currentUser())
                .build();

        DematAccount saved = repository.save(account);
        log.info("Created demat account: {} for customer: {}", accId, request.getCustId());

        // Publish event
        publishEvent(exchange, createdKey, AccountCreatedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .accId(saved.getAccId())
                .custId(saved.getCustId())
                .panNumber(saved.getPanNumber())
                .email(saved.getEmail())
                .mobileNumber(saved.getMobileNumber())
                .accountType(saved.getAccountType().name())
                .performedBy(currentUser())
                .build());

        return toResponse(saved);
    }

    // ─── Read ─────────────────────────────────────────────────────────────

    @Cacheable(value = "accounts", key = "#accId")
    public AccountResponse getAccountByAccId(String accId) {
        return repository.findByAccId(accId)
                .map(this::toResponse)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accId));
    }

    @Cacheable(value = "accounts", key = "'pan_' + #panNumber")
    public AccountResponse getAccountByPan(String panNumber) {
        return repository.findByPanNumber(panNumber)
                .map(this::toResponse)
                .orElseThrow(() -> new AccountNotFoundException("Account not found for PAN: " + panNumber));
    }

    public Page<AccountResponse> getAccountsByCustomer(String custId, Pageable pageable) {
        Page<DematAccount> accounts = repository.findByCustId(custId, pageable);
        List<AccountResponse> responses = accounts.getContent().stream().map(this::toResponse).toList();
        return new PageImpl<>(responses, pageable, accounts.getTotalElements());
    }

    public Page<AccountResponse> getAllAccounts(Pageable pageable) {
        Page<DematAccount> accounts = repository.findAll(pageable);
        List<AccountResponse> responses = accounts.getContent().stream().map(this::toResponse).toList();
        return new PageImpl<>(responses, pageable, accounts.getTotalElements());
    }

    // ─── Update ───────────────────────────────────────────────────────────

    @CachePut(value = "accounts", key = "#accId")
    public AccountResponse updateAccount(String accId, UpdateAccountRequest request) {
        DematAccount account = repository.findByAccId(accId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accId));

        if (request.getMobileNumber() != null) account.setMobileNumber(request.getMobileNumber());
        if (request.getEmail() != null) account.setEmail(request.getEmail());
        if (request.getAddress() != null) account.setAddress(toAddressEntity(request.getAddress()));
        if (request.getNomineeDetails() != null) account.setNomineeDetails(toNomineeEntity(request.getNomineeDetails()));
        if (request.getBankDetails() != null) account.setBankDetails(toBankEntity(request.getBankDetails()));
        if (request.getStatus() != null) account.setStatus(request.getStatus());
        account.setUpdatedBy(currentUser());

        DematAccount updated = repository.save(account);
        log.info("Updated demat account: {}", accId);

        publishEvent(exchange, updatedKey, AccountUpdatedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .accId(updated.getAccId())
                .custId(updated.getCustId())
                .performedBy(currentUser())
                .build());

        return toResponse(updated);
    }

    // ─── Partial Update ───────────────────────────────────────────────────

    @CachePut(value = "accounts", key = "#accId")
    public AccountResponse patchAccount(String accId, UpdateAccountRequest request) {
        return updateAccount(accId, request);  // same logic for PATCH in this design
    }

    // ─── Delete ───────────────────────────────────────────────────────────

    @CacheEvict(value = "accounts", key = "#accId")
    public void deleteAccount(String accId) {
        DematAccount account = repository.findByAccId(accId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accId));

        // Soft delete - mark as CLOSED
        account.setStatus(AccountStatus.CLOSED);
        account.setUpdatedBy(currentUser());
        repository.save(account);
        log.info("Closed demat account: {}", accId);

        publishEvent(exchange, deletedKey, AccountDeletedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .accId(account.getAccId())
                .custId(account.getCustId())
                .performedBy(currentUser())
                .build());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private void publishEvent(String exchange, String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
        } catch (Exception e) {
            log.error("Failed to publish event to RabbitMQ: {}", e.getMessage());
        }
    }

    private String currentUser() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }

    private AccountResponse toResponse(DematAccount a) {
        return AccountResponse.builder()
                .accId(a.getAccId())
                .custId(a.getCustId())
                .panNumber(a.getPanNumber())
                .mobileNumber(a.getMobileNumber())
                .email(a.getEmail())
                .address(a.getAddress() != null ? toAddressDto(a.getAddress()) : null)
                .nomineeDetails(a.getNomineeDetails() != null ? toNomineeDto(a.getNomineeDetails()) : null)
                .bankDetails(a.getBankDetails() != null ? toBankDto(a.getBankDetails()) : null)
                .kycStatus(a.getKycStatus())
                .accountType(a.getAccountType())
                .status(a.getStatus())
                .dpId(a.getDpId())
                .boId(a.getBoId())
                .cdslRegistered(a.isCdslRegistered())
                .nsdlRegistered(a.isNsdlRegistered())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }

    private DematAccount.Address toAddressEntity(AddressDTO dto) {
        return DematAccount.Address.builder()
                .line1(dto.getLine1()).line2(dto.getLine2())
                .city(dto.getCity()).state(dto.getState())
                .country(dto.getCountry()).pinCode(dto.getPinCode())
                .addressType(dto.getAddressType())
                .build();
    }

    private AddressDTO toAddressDto(DematAccount.Address a) {
        return AddressDTO.builder()
                .line1(a.getLine1()).line2(a.getLine2())
                .city(a.getCity()).state(a.getState())
                .country(a.getCountry()).pinCode(a.getPinCode())
                .addressType(a.getAddressType())
                .build();
    }

    private DematAccount.NomineeDetails toNomineeEntity(NomineeDTO dto) {
        return DematAccount.NomineeDetails.builder()
                .name(dto.getName()).relationship(dto.getRelationship())
                .dateOfBirth(dto.getDateOfBirth()).pan(dto.getPan())
                .address(dto.getAddress() != null ? toAddressEntity(dto.getAddress()) : null)
                .build();
    }

    private NomineeDTO toNomineeDto(DematAccount.NomineeDetails n) {
        return NomineeDTO.builder()
                .name(n.getName()).relationship(n.getRelationship())
                .dateOfBirth(n.getDateOfBirth()).pan(n.getPan())
                .build();
    }

    private DematAccount.BankDetails toBankEntity(BankDetailsDTO dto) {
        return DematAccount.BankDetails.builder()
                .accountNumber(dto.getAccountNumber()).ifscCode(dto.getIfscCode())
                .bankName(dto.getBankName()).branchName(dto.getBranchName())
                .accountType(dto.getAccountType())
                .build();
    }

    private BankDetailsDTO toBankDto(DematAccount.BankDetails b) {
        return BankDetailsDTO.builder()
                .accountNumber(b.getAccountNumber()).ifscCode(b.getIfscCode())
                .bankName(b.getBankName()).branchName(b.getBranchName())
                .accountType(b.getAccountType())
                .build();
    }
}
