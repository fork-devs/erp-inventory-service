package com.erp.inventory.application.usecase;

import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;

import java.util.List;
import java.util.UUID;

public interface GoodsReceiptUseCase {
    GoodsReceiptResult registerDirectReceipt(ReceiveGoodsCommand command);

    GoodsReceiptResult getById(UUID goodsReceiptId, UUID tenantId);

    List<GoodsReceiptResult> list(UUID tenantId, UUID branchId, UUID supplierId, UUID purchaseOrderId, String invoiceNumber);
}
