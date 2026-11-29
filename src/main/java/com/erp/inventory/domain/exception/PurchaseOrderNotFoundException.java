package com.erp.inventory.domain.exception;

import java.util.UUID;

public class PurchaseOrderNotFoundException extends DomainException {
    public PurchaseOrderNotFoundException(UUID id) {
        super("PURCHASE_ORDER_NOT_FOUND", "Purchase order not found with id: " + id);
    }
}
