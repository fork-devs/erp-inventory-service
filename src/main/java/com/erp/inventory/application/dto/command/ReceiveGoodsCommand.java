package com.erp.inventory.application.dto.command;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReceiveGoodsCommand(
        UUID tenantId,
        UUID branchId,
        UUID supplierId,
        UUID purchaseOrderId,
        String receiptNumber,
        String invoiceNumber,
        String receivedBy,
        Instant receivedAt,
        String notes,
        List<ReceivedItem> items
) {
    public record ReceivedItem(
            UUID productId,
            String batchNumber,
            Integer quantity,
            BigDecimal purchasePrice,
            Instant expirationDate
    ) {}
}
