package com.erp.inventory.infrastructure.persistence.repository;

import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataPurchaseOrderRepository extends JpaRepository<PurchaseOrderJpaEntity, UUID> {
    Optional<PurchaseOrderJpaEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    List<PurchaseOrderJpaEntity> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    boolean existsByOrderNumberAndTenantId(String orderNumber, UUID tenantId);
}
