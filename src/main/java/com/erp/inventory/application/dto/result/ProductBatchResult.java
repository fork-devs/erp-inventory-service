package com.erp.inventory.application.dto.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductBatchResult(
        UUID id,
        String batchNumber,
        Integer quantity,
        Integer remainingQuantity,
        BigDecimal purchasePrice,
        Instant expirationDate,
        Instant createdAt,
        UUID supplierId,
        UUID purchaseOrderId,
        UUID goodsReceiptId,
        String invoiceNumber
) {
    public ProductBatchResult(
            UUID id,
            String batchNumber,
            Integer quantity,
            Integer remainingQuantity,
            BigDecimal purchasePrice,
            Instant expirationDate,
            Instant createdAt
    ) {
        this(id, batchNumber, quantity, remainingQuantity, purchasePrice, expirationDate, createdAt,
                null, null, null, null);
    }
}
