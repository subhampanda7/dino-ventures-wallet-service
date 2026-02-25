package com.dino.wallet.service;

import com.dino.wallet.dto.*;
import com.dino.wallet.entity.*;
import com.dino.wallet.exception.InsufficientBalanceException;
import com.dino.wallet.exception.WalletNotFoundException;
import com.dino.wallet.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WalletService {

    private static final String TREASURY_ACCOUNT = "SYS-TREASURY-001";
    private static final String REVENUE_ACCOUNT = "SYS-REVENUE-001";

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse topUp(TopUpRequest request) {
        Optional<TransactionResponse> cached = checkIdempotency(request.getIdempotencyKey());
        if (cached.isPresent()) {
            return cached.get();
        }

        String transactionId = generateTransactionId();
        
        List<Wallet> wallets = lockWalletsInOrder(
                TREASURY_ACCOUNT, request.getAssetCode(),
                request.getAccountNumber(), request.getAssetCode()
        );
        
        Wallet sourceWallet = wallets.get(0);
        Wallet targetWallet = wallets.get(1);

        if (sourceWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Treasury has insufficient balance");
        }

        sourceWallet.debit(request.getAmount());
        targetWallet.credit(request.getAmount());

        createLedgerEntry(transactionId, sourceWallet, LedgerEntry.EntryType.DEBIT, 
                request.getAmount(), "Top-up transfer to " + request.getAccountNumber());
        createLedgerEntry(transactionId, targetWallet, LedgerEntry.EntryType.CREDIT, 
                request.getAmount(), "Top-up from purchase");

        walletRepository.save(sourceWallet);
        walletRepository.save(targetWallet);

        TransactionResponse response = buildResponse(transactionId, request.getAccountNumber(),
                request.getAssetCode(), "TOP_UP", request.getAmount(), targetWallet.getBalance());

        saveIdempotencyKey(request.getIdempotencyKey(), response);
        return response;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse issueBonus(BonusRequest request) {
        Optional<TransactionResponse> cached = checkIdempotency(request.getIdempotencyKey());
        if (cached.isPresent()) {
            return cached.get();
        }

        String transactionId = generateTransactionId();

        List<Wallet> wallets = lockWalletsInOrder(
                TREASURY_ACCOUNT, request.getAssetCode(),
                request.getAccountNumber(), request.getAssetCode()
        );

        Wallet sourceWallet = wallets.get(0);
        Wallet targetWallet = wallets.get(1);

        if (sourceWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Treasury has insufficient balance for bonus");
        }

        sourceWallet.debit(request.getAmount());
        targetWallet.credit(request.getAmount());

        String reason = request.getReason() != null ? request.getReason() : "Bonus credit";
        createLedgerEntry(transactionId, sourceWallet, LedgerEntry.EntryType.DEBIT, 
                request.getAmount(), "Bonus issued to " + request.getAccountNumber());
        createLedgerEntry(transactionId, targetWallet, LedgerEntry.EntryType.CREDIT, 
                request.getAmount(), reason);

        walletRepository.save(sourceWallet);
        walletRepository.save(targetWallet);

        TransactionResponse response = buildResponse(transactionId, request.getAccountNumber(),
                request.getAssetCode(), "BONUS", request.getAmount(), targetWallet.getBalance());

        saveIdempotencyKey(request.getIdempotencyKey(), response);
        return response;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse spend(SpendRequest request) {
        Optional<TransactionResponse> cached = checkIdempotency(request.getIdempotencyKey());
        if (cached.isPresent()) {
            return cached.get();
        }

        String transactionId = generateTransactionId();

        List<Wallet> wallets = lockWalletsInOrder(
                request.getAccountNumber(), request.getAssetCode(),
                REVENUE_ACCOUNT, request.getAssetCode()
        );

        Wallet sourceWallet = wallets.get(0);
        Wallet targetWallet = wallets.get(1);

        if (sourceWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        sourceWallet.debit(request.getAmount());
        targetWallet.credit(request.getAmount());

        String desc = request.getDescription() != null ? request.getDescription() : "Purchase";
        createLedgerEntry(transactionId, sourceWallet, LedgerEntry.EntryType.DEBIT, 
                request.getAmount(), desc);
        createLedgerEntry(transactionId, targetWallet, LedgerEntry.EntryType.CREDIT, 
                request.getAmount(), "Revenue from " + request.getAccountNumber());

        walletRepository.save(sourceWallet);
        walletRepository.save(targetWallet);

        TransactionResponse response = buildResponse(transactionId, request.getAccountNumber(),
                request.getAssetCode(), "SPEND", request.getAmount(), sourceWallet.getBalance());

        saveIdempotencyKey(request.getIdempotencyKey(), response);
        return response;
    }

    @Transactional(readOnly = true)
    public BalanceResponse getBalance(String accountNumber) {
        List<Wallet> wallets = walletRepository.findAllByAccountNumber(accountNumber);
        if (wallets.isEmpty()) {
            throw new WalletNotFoundException("No wallets found for account: " + accountNumber);
        }

        List<BalanceResponse.AssetBalance> balances = wallets.stream()
                .map(w -> BalanceResponse.AssetBalance.builder()
                        .assetCode(w.getAssetType().getCode())
                        .assetName(w.getAssetType().getName())
                        .balance(w.getBalance())
                        .build())
                .collect(Collectors.toList());

        return BalanceResponse.builder()
                .accountNumber(accountNumber)
                .balances(balances)
                .build();
    }

    @Transactional(readOnly = true)
    public LedgerResponse getLedger(String accountNumber) {
        List<LedgerEntry> entries = ledgerEntryRepository.findByAccountNumber(accountNumber);

        List<LedgerResponse.LedgerEntryDto> entryDtos = entries.stream()
                .map(e -> LedgerResponse.LedgerEntryDto.builder()
                        .transactionId(e.getTransactionId())
                        .assetCode(e.getWallet().getAssetType().getCode())
                        .entryType(e.getEntryType().name())
                        .amount(e.getAmount())
                        .balanceAfter(e.getBalanceAfter())
                        .description(e.getDescription())
                        .timestamp(e.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return LedgerResponse.builder()
                .accountNumber(accountNumber)
                .entries(entryDtos)
                .build();
    }

    private List<Wallet> lockWalletsInOrder(String account1, String asset1, String account2, String asset2) {
        Wallet w1 = walletRepository.findByAccountNumberAndAssetCode(account1, asset1)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found: " + account1 + "/" + asset1));
        Wallet w2 = walletRepository.findByAccountNumberAndAssetCode(account2, asset2)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found: " + account2 + "/" + asset2));

        List<Long> ids = Arrays.asList(w1.getId(), w2.getId());
        Collections.sort(ids);
        
        List<Wallet> locked = walletRepository.findAllByIdWithLockOrdered(ids);
        
        Wallet first = locked.get(0).getId().equals(w1.getId()) ? locked.get(0) : locked.get(1);
        Wallet second = locked.get(0).getId().equals(w2.getId()) ? locked.get(0) : locked.get(1);
        
        return Arrays.asList(first, second);
    }

    private void createLedgerEntry(String transactionId, Wallet wallet, LedgerEntry.EntryType type,
                                   BigDecimal amount, String description) {
        LedgerEntry entry = new LedgerEntry();
        entry.setTransactionId(transactionId);
        entry.setWallet(wallet);
        entry.setEntryType(type);
        entry.setAmount(amount);
        entry.setBalanceAfter(wallet.getBalance());
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    private String generateTransactionId() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    private TransactionResponse buildResponse(String txnId, String account, String asset,
                                              String type, BigDecimal amount, BigDecimal balance) {
        return TransactionResponse.builder()
                .transactionId(txnId)
                .accountNumber(account)
                .assetCode(asset)
                .transactionType(type)
                .amount(amount)
                .balanceAfter(balance)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private Optional<TransactionResponse> checkIdempotency(String key) {
        return idempotencyKeyRepository.findByKey(key)
                .map(ik -> {
                    try {
                        return objectMapper.readValue(ik.getResponse(), TransactionResponse.class);
                    } catch (JsonProcessingException e) {
                        return null;
                    }
                });
    }

    private void saveIdempotencyKey(String key, TransactionResponse response) {
        try {
            IdempotencyKey ik = new IdempotencyKey();
            ik.setKey(key);
            ik.setResponse(objectMapper.writeValueAsString(response));
            idempotencyKeyRepository.save(ik);
        } catch (JsonProcessingException ignored) {
        }
    }
}
