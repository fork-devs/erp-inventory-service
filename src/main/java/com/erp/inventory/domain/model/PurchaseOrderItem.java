package com.erp.inventory.domain.model;

import com.erp.inventory.domain.exception.InvalidPurchaseOrderStateException;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class PurchaseOrderItem implements Serializable {
    private final UUID id;
    private final TenantId tenantId;
    private final ProductId productId;
    private final int orderedQuantity;
    private int receivedQuantity;
    private final Money unitCost;

    public PurchaseOrderItem(UUID id,
                             TenantId tenantId,
                             ProductId productId,
                             int orderedQuantity,
                             int receivedQuantity,
                             Money unitCost) {
        if (id == null || tenantId == null || productId == null || unitCost == null) {
            throw new IllegalArgumentException("Required purchase order item fields cannot be null");
        }
        if (orderedQuantity <= 0) {
            throw new IllegalArgumentException("Ordered quantity must be greater than zero");
        }
        if (receivedQuantity < 0 || receivedQuantity > orderedQuantity) {
            throw new IllegalArgumentException("Received quantity must be between 0 and " + orderedQuantity);
        }
        this.id = id;
        this.tenantId = tenantId;
        this.productId = productId;
        this.orderedQuantity = orderedQuantity;
        this.receivedQuantity = receivedQuantity;
        this.unitCost = unitCost;
    }

    public static PurchaseOrderItem create(TenantId tenantId, ProductId productId, int orderedQuantity, Money unitCost) {
        return new PurchaseOrderItem(UUID.randomUUID(), tenantId, productId, orderedQuantity, 0, unitCost);
    }

    public void registerReceipt(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Received quantity must be greater than zero");
        }
        if (receivedQuantity + quantity > orderedQuantity) {
            throw new InvalidPurchaseOrderStateException(
                    "Cannot receive " + quantity + " units for product " + productId.getValue()
                            + "; remaining pending quantity is " + getRemainingQuantity());
        }
        this.receivedQuantity += quantity;
    }

    public int getRemainingQuantity() {
        return orderedQuantity - receivedQuantity;
    }

    public boolean isFullyReceived() {
        return receivedQuantity == orderedQuantity;
    }

    public BigDecimal getLineTotal() {
        return unitCost.getAmount().multiply(BigDecimal.valueOf(orderedQuantity));
    }

    public UUID getId() { return id; }
    public TenantId getTenantId() { return tenantId; }
    public ProductId getProductId() { return productId; }
    public int getOrderedQuantity() { return orderedQuantity; }
    public int getReceivedQuantity() { return receivedQuantity; }
    public Money getUnitCost() { return unitCost; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PurchaseOrderItem that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
