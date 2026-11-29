package com.erp.inventory.interfaces.rest.dto.request;

import com.erp.inventory.domain.model.PurchaseOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreatePurchaseOrderRequest(
        @NotNull(message = "Branch ID is required")
        UUID branchId,

        @NotNull(message = "Supplier ID is required")
        UUID supplierId,

        @Size(max = 80, message = "Order number cannot exceed 80 characters")
        String orderNumber,

        PurchaseOrderStatus initialStatus,

        Instant expectedDeliveryDate,

        String notes,

        @NotEmpty(message = "Purchase order must contain at least one item")
        @Valid
        List<ItemRequest> items
) {
    public record ItemRequest(
            @NotNull(message = "Product ID is required")
            UUID productId,

            @NotNull(message = "Ordered quantity is required")
            @Min(value = 1, message = "Ordered quantity must be at least 1")
            Integer orderedQuantity,

            @NotNull(message = "Unit cost is required")
            @DecimalMin(value = "0.0", inclusive = true, message = "Unit cost cannot be negative")
            BigDecimal unitCost
    ) {}
}
