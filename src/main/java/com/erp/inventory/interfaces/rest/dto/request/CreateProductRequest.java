package com.erp.inventory.interfaces.rest.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateProductRequest(
        @NotNull(message = "Branch ID is required")
        UUID branchId,

        @NotBlank(message = "Category cannot be blank")
        @Size(max = 100, message = "Category cannot exceed 100 characters")
        String category,

        @NotBlank(message = "Name cannot be blank")
        @Size(max = 255, message = "Name cannot exceed 255 characters")
        String name,

        @NotBlank(message = "SKU cannot be blank")
        @Size(max = 100, message = "SKU cannot exceed 100 characters")
        String sku,

        String description,

        @NotNull(message = "Sale price is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Sale price cannot be negative")
        BigDecimal salePrice,

        @NotNull(message = "Minimum stock is required")
        @Min(value = 0, message = "Minimum stock cannot be negative")
        Integer minimumStock,

        @Size(max = 100, message = "MPN cannot exceed 100 characters")
        String mpn,

        @Size(max = 30, message = "Unit of measure cannot exceed 30 characters")
        String unitOfMeasure,

        @Size(max = 100, message = "Warehouse location cannot exceed 100 characters")
        String warehouseLocation,

        @Min(value = 0, message = "Maximum stock cannot be negative")
        Integer maximumStock,

        String compatibility
) {}
