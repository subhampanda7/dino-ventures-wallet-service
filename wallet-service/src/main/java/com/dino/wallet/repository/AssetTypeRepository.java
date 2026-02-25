package com.dino.wallet.repository;

import com.dino.wallet.entity.AssetType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AssetTypeRepository extends JpaRepository<AssetType, Long> {
    Optional<AssetType> findByCode(String code);
}
