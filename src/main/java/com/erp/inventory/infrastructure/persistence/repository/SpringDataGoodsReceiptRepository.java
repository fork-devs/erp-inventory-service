package com.erp.inventory.infrastructure.persistence.repository;

import com.erp.inventory.infrastructure.persistence.entity.GoodsReceiptJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataGoodsReceiptRepository extends JpaRepository<GoodsReceiptJpaEntity, UUID> {
    Optional<GoodsReceiptJpaEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    List<GoodsReceiptJpaEntity> findAllByTenantIdOrderByReceivedAtDesc(UUID tenantId);

    boolean existsByReceiptNumberAndTenantId(String receiptNumber, UUID tenantId);
}
