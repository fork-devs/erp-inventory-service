package com.erp.inventory.interfaces.rest.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderItemResponse(
        UUID id,
        UUID productId,
        Integer orderedQuantity,
        Integer receivedQuantity,
        BigDecimal unitCost,
        BigDecimal lineTotal
) {}
