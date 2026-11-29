package com.erp.inventory.domain.exception;

import java.util.UUID;

public class GoodsReceiptNotFoundException extends DomainException {
    public GoodsReceiptNotFoundException(UUID id) {
        super("GOODS_RECEIPT_NOT_FOUND", "Goods receipt not found with id: " + id);
    }
}
