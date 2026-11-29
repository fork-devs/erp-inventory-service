package com.erp.inventory.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GoodsReceiptResponse(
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
        List<ProductBatchResponse> createdBatches
) {}
