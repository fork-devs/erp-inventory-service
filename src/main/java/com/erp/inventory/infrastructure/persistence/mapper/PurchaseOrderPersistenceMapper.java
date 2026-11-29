package com.erp.inventory.infrastructure.persistence.mapper;

import com.erp.inventory.domain.model.PurchaseOrder;
import com.erp.inventory.domain.model.PurchaseOrderItem;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderItemJpaEntity;
import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderJpaEntity;

import java.util.List;
import java.util.stream.Collectors;

public final class PurchaseOrderPersistenceMapper {
    private PurchaseOrderPersistenceMapper() {}

    public static PurchaseOrderJpaEntity toEntity(PurchaseOrder po) {
        return new PurchaseOrderJpaEntity(
                po.getId().getValue(),
                po.getTenantId().getValue(),
                po.getBranchId().getValue(),
                po.getSupplierId().getValue(),
                po.getOrderNumber(),
                po.getStatus().name(),
                po.getExpectedDeliveryDate(),
                po.getNotes(),
                po.getTotalAmount().getAmount(),
                po.getCreatedAt(),
                po.getUpdatedAt()
        );
    }

    public static List<PurchaseOrderItemJpaEntity> toItemEntities(PurchaseOrder po) {
        return po.getItems().stream()
                .map(item -> new PurchaseOrderItemJpaEntity(
                        item.getId(),
                        item.getTenantId().getValue(),
                        po.getId().getValue(),
                        item.getProductId().getValue(),
                        item.getOrderedQuantity(),
                        item.getReceivedQuantity(),
                        item.getUnitCost().getAmount()
                ))
                .collect(Collectors.toList());
    }

    public static PurchaseOrder toDomain(PurchaseOrderJpaEntity e, List<PurchaseOrderItemJpaEntity> itemEntities) {
        List<PurchaseOrderItem> items = itemEntities.stream()
                .map(ie -> new PurchaseOrderItem(
                        ie.getId(),
                        new TenantId(ie.getTenantId()),
                        new ProductId(ie.getProductId()),
                        ie.getOrderedQuantity(),
                        ie.getReceivedQuantity(),
                        Money.of(ie.getUnitCost())
                ))
                .collect(Collectors.toList());

        return new PurchaseOrder(
                new PurchaseOrderId(e.getId()),
                new TenantId(e.getTenantId()),
                new BranchId(e.getBranchId()),
                new SupplierId(e.getSupplierId()),
                e.getOrderNumber(),
                PurchaseOrderStatus.valueOf(e.getStatus()),
                e.getExpectedDeliveryDate(),
                e.getNotes(),
                Money.of(e.getTotalAmount()),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                items
        );
    }
}
