package com.erp.inventory.application.dto.command;

import com.erp.inventory.domain.model.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreatePurchaseOrderCommand(
        UUID tenantId,
        UUID branchId,
        UUID supplierId,
        String orderNumber,
        PurchaseOrderStatus initialStatus,
        Instant expectedDeliveryDate,
        String notes,
        List<Item> items
) {
    public record Item(UUID productId, Integer orderedQuantity, BigDecimal unitCost) {}
}
