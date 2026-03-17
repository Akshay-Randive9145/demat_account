package com.demat.account.controller;

import com.demat.account.dto.DematAccountDTOs.*;
import com.demat.account.service.DematAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/demat/accounts")
@RequiredArgsConstructor
public class DematAccountController {

    private final DematAccountService service;

    // POST /api/v1/demat/accounts
    @PostMapping
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<ApiResponse<AccountResponse>> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {
        AccountResponse response = service.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Demat account created successfully"));
    }

    // GET /api/v1/demat/accounts/{accId}
    @GetMapping("/{accId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN','READONLY')")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccount(@PathVariable String accId) {
        return ResponseEntity.ok(
                ApiResponse.success(service.getAccountByAccId(accId), "Account fetched"));
    }

    // GET /api/v1/demat/accounts?page=0&size=10
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<AccountResponse>>> getAllAccounts(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(service.getAllAccounts(pageable), "Accounts fetched"));
    }

    // GET /api/v1/demat/accounts/customer/{custId}
    @GetMapping("/customer/{custId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<ApiResponse<Page<AccountResponse>>> getAccountsByCustomer(
            @PathVariable String custId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(service.getAccountsByCustomer(custId, pageable), "Accounts fetched"));
    }

    // GET /api/v1/demat/accounts/pan/{panNumber}
    @GetMapping("/pan/{panNumber}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountByPan(@PathVariable String panNumber) {
        return ResponseEntity.ok(
                ApiResponse.success(service.getAccountByPan(panNumber), "Account fetched"));
    }

    // PUT /api/v1/demat/accounts/{accId}
    @PutMapping("/{accId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccount(
            @PathVariable String accId,
            @Valid @RequestBody UpdateAccountRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(service.updateAccount(accId, request), "Account updated"));
    }

    // PATCH /api/v1/demat/accounts/{accId}
    @PatchMapping("/{accId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<ApiResponse<AccountResponse>> patchAccount(
            @PathVariable String accId,
            @RequestBody UpdateAccountRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(service.patchAccount(accId, request), "Account patched"));
    }

    // DELETE /api/v1/demat/accounts/{accId}
    @DeleteMapping("/{accId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(@PathVariable String accId) {
        service.deleteAccount(accId);
        return ResponseEntity.ok(ApiResponse.success(null, "Account closed successfully"));
    }
}
