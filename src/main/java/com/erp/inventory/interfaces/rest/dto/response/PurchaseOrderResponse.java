package com.erp.inventory.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        UUID tenantId,
        UUID branchId,
        UUID supplierId,
        String orderNumber,
        String status,
        Instant expectedDeliveryDate,
        String notes,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant updatedAt,
        List<PurchaseOrderItemResponse> items
) {}
