package com.erp.inventory.application.dto.command;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateProductCommand(
        UUID tenantId,
        UUID branchId,
        String category,
        String name,
        String sku,
        String description,
        BigDecimal salePrice,
        Integer minimumStock,
        String mpn,
        String unitOfMeasure,
        String warehouseLocation,
        Integer maximumStock,
        String compatibility
) {
    public CreateProductCommand(
            UUID tenantId,
            UUID branchId,
            String category,
            String name,
            String sku,
            String description,
            BigDecimal salePrice,
            Integer minimumStock
    ) {
        this(tenantId, branchId, category, name, sku, description, salePrice, minimumStock,
                null, "UNIT", null, null, null);
    }
}
