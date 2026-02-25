package com.dino.wallet.repository;

import com.dino.wallet.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.account.accountNumber = :accountNumber AND w.assetType.code = :assetCode")
    Optional<Wallet> findByAccountNumberAndAssetCodeWithLock(
            @Param("accountNumber") String accountNumber,
            @Param("assetCode") String assetCode);

    @Query("SELECT w FROM Wallet w WHERE w.account.accountNumber = :accountNumber AND w.assetType.code = :assetCode")
    Optional<Wallet> findByAccountNumberAndAssetCode(
            @Param("accountNumber") String accountNumber,
            @Param("assetCode") String assetCode);

    @Query("SELECT w FROM Wallet w JOIN FETCH w.assetType WHERE w.account.accountNumber = :accountNumber")
    List<Wallet> findAllByAccountNumber(@Param("accountNumber") String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id IN :ids ORDER BY w.id ASC")
    List<Wallet> findAllByIdWithLockOrdered(@Param("ids") List<Long> ids);
}
