package com.erp.inventory.infrastructure.persistence.repository;

import com.erp.inventory.infrastructure.persistence.entity.SupplierJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataSupplierRepository extends JpaRepository<SupplierJpaEntity, UUID> {
    Optional<SupplierJpaEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    List<SupplierJpaEntity> findAllByTenantId(UUID tenantId);

    boolean existsByTaxIdAndTenantId(String taxId, UUID tenantId);

    boolean existsByTaxIdAndTenantIdAndIdNot(String taxId, UUID tenantId, UUID id);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
