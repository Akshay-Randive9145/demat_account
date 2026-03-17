package com.demat.account.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "demat_accounts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DematAccount {

    @Id
    private String id;

    @Field("acc_id")
    @Indexed(unique = true)
    private String accId;

    @Field("cust_id")
    @Indexed
    private String custId;

    @Field("pan_number")
    @Indexed(unique = true)
    private String panNumber;

    @Field("mobile_number")
    @Indexed
    private String mobileNumber;

    @Field("email")
    @Indexed
    private String email;

    @Field("address")
    private Address address;

    @Field("nominee_details")
    private NomineeDetails nomineeDetails;

    @Field("bank_details")
    private BankDetails bankDetails;

    @Field("kyc_status")
    private KycStatus kycStatus;

    @Field("account_type")
    private AccountType accountType;

    @Field("dp_id")
    private String dpId;          // Depository Participant ID

    @Field("bo_id")
    private String boId;          // Beneficial Owner ID

    @Field("cdsl_registered")
    private boolean cdslRegistered;

    @Field("nsdl_registered")
    private boolean nsdlRegistered;

    @Field("status")
    @Builder.Default
    private AccountStatus status = AccountStatus.ACTIVE;

    @Field("created_by")
    private String createdBy;

    @Field("updated_by")
    private String updatedBy;

    @CreatedDate
    @Field("created_at")
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private LocalDateTime updatedAt;

    // ── Nested classes ──────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Address {
        private String line1;
        private String line2;
        private String city;
        private String state;
        private String country;
        @Field("pin_code")
        private String pinCode;
        @Field("address_type")
        private AddressType addressType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NomineeDetails {
        private String name;
        private String relationship;
        @Field("date_of_birth")
        private String dateOfBirth;
        private String pan;
        private Address address;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BankDetails {
        @Field("account_number")
        private String accountNumber;
        private String ifscCode;
        @Field("bank_name")
        private String bankName;
        @Field("branch_name")
        private String branchName;
        @Field("account_type")
        private String accountType;
        private boolean verified;
    }

    public enum AccountStatus { ACTIVE, INACTIVE, SUSPENDED, CLOSED, PENDING }
    public enum AccountType  { INDIVIDUAL, CORPORATE, NRI, HUF }
    public enum KycStatus    { PENDING, VERIFIED, REJECTED, EXPIRED }
    public enum AddressType  { PERMANENT, CORRESPONDENCE, BOTH }
}
