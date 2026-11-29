package com.erp.inventory.infrastructure.persistence.mapper;

import com.erp.inventory.domain.model.GoodsReceipt;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.GoodsReceiptId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.entity.GoodsReceiptJpaEntity;

public final class GoodsReceiptPersistenceMapper {
    private GoodsReceiptPersistenceMapper() {}

    public static GoodsReceiptJpaEntity toEntity(GoodsReceipt grn) {
        return new GoodsReceiptJpaEntity(
                grn.getId().getValue(),
                grn.getTenantId().getValue(),
                grn.getBranchId().getValue(),
                grn.getSupplierId().getValue(),
                grn.getPurchaseOrderId() != null ? grn.getPurchaseOrderId().getValue() : null,
                grn.getReceiptNumber(),
                grn.getInvoiceNumber(),
                grn.getReceivedBy(),
                grn.getReceivedAt(),
                grn.getNotes(),
                grn.getTotalCost().getAmount(),
                grn.getCreatedAt()
        );
    }

    public static GoodsReceipt toDomain(GoodsReceiptJpaEntity e) {
        return new GoodsReceipt(
                new GoodsReceiptId(e.getId()),
                new TenantId(e.getTenantId()),
                new BranchId(e.getBranchId()),
                new SupplierId(e.getSupplierId()),
                e.getPurchaseOrderId() != null ? new PurchaseOrderId(e.getPurchaseOrderId()) : null,
                e.getReceiptNumber(),
                e.getInvoiceNumber(),
                e.getReceivedBy(),
                e.getReceivedAt(),
                e.getNotes(),
                Money.of(e.getTotalCost()),
                e.getCreatedAt()
        );
    }
}
