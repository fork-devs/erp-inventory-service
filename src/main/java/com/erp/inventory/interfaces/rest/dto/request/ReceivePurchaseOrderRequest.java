package com.erp.inventory.interfaces.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReceivePurchaseOrderRequest(
        @Size(max = 80, message = "Receipt number cannot exceed 80 characters")
        String receiptNumber,

        @NotBlank(message = "Supplier invoice number is required")
        @Size(max = 100, message = "Invoice number cannot exceed 100 characters")
        String invoiceNumber,

        @Size(max = 150, message = "Received by cannot exceed 150 characters")
        String receivedBy,

        Instant receivedAt,

        String notes,

        @NotEmpty(message = "At least one received item is required")
        @Valid
        List<ReceivedItemRequest> items
) {
    public record ReceivedItemRequest(
            @NotNull(message = "Product ID is required")
            UUID productId,

            @NotBlank(message = "Batch number is required")
            @Size(max = 100, message = "Batch number cannot exceed 100 characters")
            String batchNumber,

            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be at least 1")
            Integer quantity,

            @NotNull(message = "Purchase price is required")
            @DecimalMin(value = "0.0", inclusive = true, message = "Purchase price cannot be negative")
            BigDecimal purchasePrice,

            Instant expirationDate
    ) {}
}
