package com.erp.inventory.domain.model;

import com.erp.inventory.domain.exception.InvalidPurchaseOrderStateException;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Domain aggregate representing a supplier purchase order. */
public class PurchaseOrder implements Serializable {
    private final PurchaseOrderId id;
    private final TenantId tenantId;
    private final BranchId branchId;
    private final SupplierId supplierId;
    private final String orderNumber;
    private PurchaseOrderStatus status;
    private final Instant expectedDeliveryDate;
    private final String notes;
    private Money totalAmount;
    private final Instant createdAt;
    private Instant updatedAt;
    private final List<PurchaseOrderItem> items;

    public PurchaseOrder(PurchaseOrderId id,
                         TenantId tenantId,
                         BranchId branchId,
                         SupplierId supplierId,
                         String orderNumber,
                         PurchaseOrderStatus status,
                         Instant expectedDeliveryDate,
                         String notes,
                         Money totalAmount,
                         Instant createdAt,
                         Instant updatedAt,
                         List<PurchaseOrderItem> items) {
        if (id == null || tenantId == null || branchId == null || supplierId == null) {
            throw new IllegalArgumentException("Required purchase order fields cannot be null");
        }
        if (orderNumber == null || orderNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Order number cannot be empty");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Purchase order must contain at least one item");
        }
        this.id = id;
        this.tenantId = tenantId;
        this.branchId = branchId;
        this.supplierId = supplierId;
        this.orderNumber = orderNumber.trim();
        this.status = status != null ? status : PurchaseOrderStatus.DRAFT;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.notes = notes != null ? notes.trim() : null;
        this.items = new ArrayList<>(items);
        this.totalAmount = totalAmount != null ? totalAmount : computeTotal(this.items);
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public static PurchaseOrder create(TenantId tenantId,
                                       BranchId branchId,
                                       SupplierId supplierId,
                                       String orderNumber,
                                       PurchaseOrderStatus initialStatus,
                                       Instant expectedDeliveryDate,
                                       String notes,
                                       List<PurchaseOrderItem> items) {
        if (initialStatus != null && initialStatus != PurchaseOrderStatus.DRAFT && initialStatus != PurchaseOrderStatus.SENT) {
            throw new InvalidPurchaseOrderStateException("Initial status must be DRAFT or SENT");
        }
        Instant now = Instant.now();
        return new PurchaseOrder(
                PurchaseOrderId.generate(),
                tenantId,
                branchId,
                supplierId,
                orderNumber,
                initialStatus != null ? initialStatus : PurchaseOrderStatus.DRAFT,
                expectedDeliveryDate,
                notes,
                computeTotal(items),
                now,
                now,
                items
        );
    }

    public void transitionTo(PurchaseOrderStatus targetStatus) {
        if (targetStatus == null) {
            throw new IllegalArgumentException("Target status cannot be null");
        }
        if (this.status == PurchaseOrderStatus.RECEIVED || this.status == PurchaseOrderStatus.CANCELLED) {
            throw new InvalidPurchaseOrderStateException("Cannot change status from " + this.status);
        }
        if (targetStatus == PurchaseOrderStatus.CANCELLED && this.status == PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new InvalidPurchaseOrderStateException("Cannot cancel a partially received purchase order");
        }
        if (targetStatus != PurchaseOrderStatus.SENT && targetStatus != PurchaseOrderStatus.CANCELLED) {
            throw new InvalidPurchaseOrderStateException("Manual transition only supports SENT or CANCELLED");
        }
        this.status = targetStatus;
        this.updatedAt = Instant.now();
    }

    public void receiveItem(ProductId productId, int quantity) {
        if (this.status == PurchaseOrderStatus.CANCELLED || this.status == PurchaseOrderStatus.RECEIVED) {
            throw new InvalidPurchaseOrderStateException("Cannot receive items for purchase order in status " + this.status);
        }
        PurchaseOrderItem item = items.stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new InvalidPurchaseOrderStateException(
                        "Product " + productId.getValue() + " is not part of purchase order " + orderNumber));
        item.registerReceipt(quantity);
        boolean allReceived = items.stream().allMatch(PurchaseOrderItem::isFullyReceived);
        this.status = allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
        this.updatedAt = Instant.now();
    }

    private static Money computeTotal(List<PurchaseOrderItem> items) {
        BigDecimal total = items.stream()
                .map(PurchaseOrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return Money.of(total);
    }

    public PurchaseOrderId getId() { return id; }
    public TenantId getTenantId() { return tenantId; }
    public BranchId getBranchId() { return branchId; }
    public SupplierId getSupplierId() { return supplierId; }
    public String getOrderNumber() { return orderNumber; }
    public PurchaseOrderStatus getStatus() { return status; }
    public Instant getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public String getNotes() { return notes; }
    public Money getTotalAmount() { return totalAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<PurchaseOrderItem> getItems() { return Collections.unmodifiableList(items); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PurchaseOrder that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
