package com.erp.inventory.interfaces.rest.dto.request;

import com.erp.inventory.domain.model.PurchaseOrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePurchaseOrderStatusRequest(
        @NotNull(message = "Status is required")
        PurchaseOrderStatus status
) {}
