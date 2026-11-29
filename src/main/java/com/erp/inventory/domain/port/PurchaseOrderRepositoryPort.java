package com.erp.inventory.domain.port;

import com.erp.inventory.domain.model.PurchaseOrder;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepositoryPort {
    PurchaseOrder save(PurchaseOrder purchaseOrder);

    Optional<PurchaseOrder> findById(PurchaseOrderId id, TenantId tenantId);

    List<PurchaseOrder> findByFilters(TenantId tenantId, BranchId branchId, SupplierId supplierId, PurchaseOrderStatus status);

    boolean existsByOrderNumberAndTenantId(String orderNumber, TenantId tenantId);
}
