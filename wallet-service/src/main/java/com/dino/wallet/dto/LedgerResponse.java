package com.dino.wallet.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class LedgerResponse {
    private String accountNumber;
    private List<LedgerEntryDto> entries;

    @Data
    @Builder
    public static class LedgerEntryDto {
        private String transactionId;
        private String assetCode;
        private String entryType;
        private BigDecimal amount;
        private BigDecimal balanceAfter;
        private String description;
        private LocalDateTime timestamp;
    }
}
