package com.erp.inventory.infrastructure.persistence.repository;

import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderItemJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataPurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItemJpaEntity, UUID> {
    List<PurchaseOrderItemJpaEntity> findByPurchaseOrderIdAndTenantId(UUID purchaseOrderId, UUID tenantId);
}
