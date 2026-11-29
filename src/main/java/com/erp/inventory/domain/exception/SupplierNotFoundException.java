package com.erp.inventory.domain.exception;

import java.util.UUID;

public class SupplierNotFoundException extends DomainException {
    public SupplierNotFoundException(UUID id) {
        super("SUPPLIER_NOT_FOUND", "Supplier not found with id: " + id);
    }
}
