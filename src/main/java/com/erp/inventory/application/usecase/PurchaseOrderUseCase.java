package com.erp.inventory.application.usecase;

import com.erp.inventory.application.dto.command.CreatePurchaseOrderCommand;
import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.PurchaseOrderResult;
import com.erp.inventory.domain.model.PurchaseOrderStatus;

import java.util.List;
import java.util.UUID;

public interface PurchaseOrderUseCase {
    PurchaseOrderResult create(CreatePurchaseOrderCommand command);

    PurchaseOrderResult getById(UUID purchaseOrderId, UUID tenantId);

    List<PurchaseOrderResult> list(UUID tenantId, UUID branchId, UUID supplierId, PurchaseOrderStatus status);

    PurchaseOrderResult updateStatus(UUID purchaseOrderId, UUID tenantId, PurchaseOrderStatus targetStatus);

    GoodsReceiptResult receive(ReceiveGoodsCommand command);
}
