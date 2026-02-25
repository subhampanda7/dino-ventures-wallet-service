package com.dino.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class SpendRequest {
    @NotBlank
    private String accountNumber;
    
    @NotBlank
    private String assetCode;
    
    @NotNull
    @DecimalMin(value = "0.0001")
    private BigDecimal amount;
    
    private String description;
    
    @NotBlank
    private String idempotencyKey;
}
