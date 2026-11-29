package com.erp.inventory.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductBatchResponse(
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
    public ProductBatchResponse(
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
