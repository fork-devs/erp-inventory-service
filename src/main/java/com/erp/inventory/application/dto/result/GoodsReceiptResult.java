package com.erp.inventory.application.dto.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GoodsReceiptResult(
        UUID id,
        UUID tenantId,
        UUID branchId,
        UUID supplierId,
        UUID purchaseOrderId,
        String receiptNumber,
        String invoiceNumber,
        String receivedBy,
        Instant receivedAt,
        String notes,
        BigDecimal totalCost,
        Instant createdAt,
        List<ProductBatchResult> createdBatches
) {}
