package com.erp.inventory.application.dto.command;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductCommand(
        UUID tenantId,
        UUID productId,
        String category,
        String name,
        String description,
        BigDecimal salePrice,
        Integer minimumStock,
        String mpn,
        String unitOfMeasure,
        String warehouseLocation,
        Integer maximumStock,
        String compatibility
) {
    public UpdateProductCommand(
            UUID tenantId,
            UUID productId,
            String category,
            String name,
            String description,
            BigDecimal salePrice,
            Integer minimumStock
    ) {
        this(tenantId, productId, category, name, description, salePrice, minimumStock,
                null, "UNIT", null, null, null);
    }
}
