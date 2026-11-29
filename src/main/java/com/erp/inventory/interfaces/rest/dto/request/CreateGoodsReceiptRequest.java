package com.erp.inventory.interfaces.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateGoodsReceiptRequest(
        @NotNull(message = "Branch ID is required")
        UUID branchId,

        @NotNull(message = "Supplier ID is required")
        UUID supplierId,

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
        List<ReceivePurchaseOrderRequest.ReceivedItemRequest> items
) {}
