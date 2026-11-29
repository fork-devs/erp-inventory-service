package com.erp.inventory.domain.exception;

public class InvalidPurchaseOrderStateException extends DomainException {
    public InvalidPurchaseOrderStateException(String message) {
        super("INVALID_PURCHASE_ORDER_STATE", message);
    }
}
