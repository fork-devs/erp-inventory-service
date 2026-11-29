package com.erp.inventory.application.dto.result;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderItemResult(
        UUID id,
        UUID productId,
        Integer orderedQuantity,
        Integer receivedQuantity,
        BigDecimal unitCost,
        BigDecimal lineTotal
) {}
