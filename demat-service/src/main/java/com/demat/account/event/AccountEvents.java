package com.demat.account.event;

import lombok.*;
import java.time.LocalDateTime;

public class AccountEvents {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AccountCreatedEvent {
        private String eventId;
        private String accId;
        private String custId;
        private String panNumber;
        private String email;
        private String mobileNumber;
        private String accountType;
        private String performedBy;
        @Builder.Default
        private LocalDateTime eventTime = LocalDateTime.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AccountUpdatedEvent {
        private String eventId;
        private String accId;
        private String custId;
        private String changedFields;
        private String performedBy;
        @Builder.Default
        private LocalDateTime eventTime = LocalDateTime.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AccountDeletedEvent {
        private String eventId;
        private String accId;
        private String custId;
        private String reason;
        private String performedBy;
        @Builder.Default
        private LocalDateTime eventTime = LocalDateTime.now();
    }
}
