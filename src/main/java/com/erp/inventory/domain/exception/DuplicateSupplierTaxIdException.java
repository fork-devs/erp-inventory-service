package com.erp.inventory.domain.exception;

public class DuplicateSupplierTaxIdException extends DomainException {
    public DuplicateSupplierTaxIdException(String taxId) {
        super("DUPLICATE_SUPPLIER_TAX_ID", "Supplier already exists with taxId: " + taxId);
    }
}
