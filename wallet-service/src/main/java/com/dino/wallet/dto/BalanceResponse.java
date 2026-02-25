package com.dino.wallet.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class BalanceResponse {
    private String accountNumber;
    private List<AssetBalance> balances;

    @Data
    @Builder
    public static class AssetBalance {
        private String assetCode;
        private String assetName;
        private BigDecimal balance;
    }
}
