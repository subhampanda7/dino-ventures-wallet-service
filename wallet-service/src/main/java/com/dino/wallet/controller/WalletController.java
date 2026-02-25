package com.dino.wallet.controller;

import com.dino.wallet.dto.*;
import com.dino.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping("/topup")
    public ResponseEntity<TransactionResponse> topUp(@Valid @RequestBody TopUpRequest request) {
        return ResponseEntity.ok(walletService.topUp(request));
    }

    @PostMapping("/bonus")
    public ResponseEntity<TransactionResponse> issueBonus(@Valid @RequestBody BonusRequest request) {
        return ResponseEntity.ok(walletService.issueBonus(request));
    }

    @PostMapping("/spend")
    public ResponseEntity<TransactionResponse> spend(@Valid @RequestBody SpendRequest request) {
        return ResponseEntity.ok(walletService.spend(request));
    }

    @GetMapping("/balance/{accountNumber}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String accountNumber) {
        return ResponseEntity.ok(walletService.getBalance(accountNumber));
    }

    @GetMapping("/ledger/{accountNumber}")
    public ResponseEntity<LedgerResponse> getLedger(@PathVariable String accountNumber) {
        return ResponseEntity.ok(walletService.getLedger(accountNumber));
    }
}
