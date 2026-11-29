package com.erp.inventory.domain.port;

import com.erp.inventory.domain.model.Supplier;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.util.List;
import java.util.Optional;

public interface SupplierRepositoryPort {
    Supplier save(Supplier supplier);

    Optional<Supplier> findById(SupplierId id, TenantId tenantId);

    List<Supplier> findAllByTenantId(TenantId tenantId);

    boolean existsByTaxIdAndTenantId(String taxId, TenantId tenantId);

    boolean existsByTaxIdAndTenantIdAndIdNot(String taxId, TenantId tenantId, SupplierId id);

    boolean existsById(SupplierId id, TenantId tenantId);
}
