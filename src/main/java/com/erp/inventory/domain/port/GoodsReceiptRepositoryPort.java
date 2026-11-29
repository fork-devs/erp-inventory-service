package com.erp.inventory.domain.port;

import com.erp.inventory.domain.model.GoodsReceipt;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.GoodsReceiptId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.util.List;
import java.util.Optional;

public interface GoodsReceiptRepositoryPort {
    GoodsReceipt save(GoodsReceipt goodsReceipt);

    Optional<GoodsReceipt> findById(GoodsReceiptId id, TenantId tenantId);

    List<GoodsReceipt> findByFilters(TenantId tenantId, BranchId branchId, SupplierId supplierId, PurchaseOrderId purchaseOrderId, String invoiceNumber);

    boolean existsByReceiptNumberAndTenantId(String receiptNumber, TenantId tenantId);
}
