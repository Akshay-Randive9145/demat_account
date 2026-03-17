package com.demat.account.dto;

import com.demat.account.entity.DematAccount.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

// ─────────────────────────────────────────────────────────────────────────────
//  Request DTOs
// ─────────────────────────────────────────────────────────────────────────────

public class DematAccountDTOs {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateAccountRequest {

        @NotBlank(message = "Customer ID is required")
        private String custId;

        @NotBlank(message = "PAN number is required")
        @Pattern(regexp = "[A-Z]{5}[0-9]{4}[A-Z]", message = "Invalid PAN format")
        private String panNumber;

        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Indian mobile number")
        private String mobileNumber;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotNull(message = "Address is required")
        @Valid
        private AddressDTO address;

        @Valid
        private NomineeDTO nomineeDetails;

        @Valid
        private BankDetailsDTO bankDetails;

        @NotNull(message = "Account type is required")
        private AccountType accountType;

        private String dpId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateAccountRequest {

        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Indian mobile number")
        private String mobileNumber;

        @Email(message = "Invalid email format")
        private String email;

        @Valid
        private AddressDTO address;

        @Valid
        private NomineeDTO nomineeDetails;

        @Valid
        private BankDetailsDTO bankDetails;

        private AccountStatus status;
    }

    // ─── Nested request DTOs ──────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AddressDTO {
        @NotBlank private String line1;
        private String line2;
        @NotBlank private String city;
        @NotBlank private String state;
        @NotBlank private String country;
        @NotBlank @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Invalid PIN code") private String pinCode;
        private AddressType addressType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NomineeDTO {
        @NotBlank private String name;
        @NotBlank private String relationship;
        private String dateOfBirth;
        private String pan;
        private AddressDTO address;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BankDetailsDTO {
        @NotBlank private String accountNumber;
        @NotBlank @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Invalid IFSC code") private String ifscCode;
        @NotBlank private String bankName;
        private String branchName;
        private String accountType;
    }

    // ─── Response DTO ─────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AccountResponse {
        private String accId;
        private String custId;
        private String panNumber;
        private String mobileNumber;
        private String email;
        private AddressDTO address;
        private NomineeDTO nomineeDetails;
        private BankDetailsDTO bankDetails;
        private KycStatus kycStatus;
        private AccountType accountType;
        private AccountStatus status;
        private String dpId;
        private String boId;
        private boolean cdslRegistered;
        private boolean nsdlRegistered;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ─── Auth DTOs ────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoginRequest {
        @NotBlank private String username;
        @NotBlank private String password;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LoginResponse {
        private String accessToken;
        private String refreshToken;
        private long accessTokenExpiresIn;
        private String tokenType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshTokenRequest {
        @NotBlank private String refreshToken;
    }

    // ─── Generic API response wrapper ─────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;
        private LocalDateTime timestamp;

        public static <T> ApiResponse<T> success(T data, String message) {
            return ApiResponse.<T>builder()
                    .success(true).message(message).data(data)
                    .timestamp(LocalDateTime.now()).build();
        }

        public static <T> ApiResponse<T> error(String message) {
            return ApiResponse.<T>builder()
                    .success(false).message(message)
                    .timestamp(LocalDateTime.now()).build();
        }
    }
}
