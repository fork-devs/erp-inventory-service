package com.erp.inventory.domain.model;

import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.GoodsReceiptId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** Domain aggregate representing a warehouse goods receipt linked to a supplier invoice and optional purchase order. */
public class GoodsReceipt implements Serializable {
    private final GoodsReceiptId id;
    private final TenantId tenantId;
    private final BranchId branchId;
    private final SupplierId supplierId;
    private final PurchaseOrderId purchaseOrderId;
    private final String receiptNumber;
    private final String invoiceNumber;
    private final String receivedBy;
    private final Instant receivedAt;
    private final String notes;
    private final Money totalCost;
    private final Instant createdAt;

    public GoodsReceipt(GoodsReceiptId id,
                        TenantId tenantId,
                        BranchId branchId,
                        SupplierId supplierId,
                        PurchaseOrderId purchaseOrderId,
                        String receiptNumber,
                        String invoiceNumber,
                        String receivedBy,
                        Instant receivedAt,
                        String notes,
                        Money totalCost,
                        Instant createdAt) {
        if (id == null || tenantId == null || branchId == null || supplierId == null || totalCost == null) {
            throw new IllegalArgumentException("Required goods receipt fields cannot be null");
        }
        if (receiptNumber == null || receiptNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Receipt number cannot be empty");
        }
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier invoice number cannot be empty");
        }
        this.id = id;
        this.tenantId = tenantId;
        this.branchId = branchId;
        this.supplierId = supplierId;
        this.purchaseOrderId = purchaseOrderId;
        this.receiptNumber = receiptNumber.trim();
        this.invoiceNumber = invoiceNumber.trim();
        this.receivedBy = (receivedBy != null && !receivedBy.trim().isEmpty()) ? receivedBy.trim() : null;
        this.receivedAt = receivedAt != null ? receivedAt : Instant.now();
        this.notes = (notes != null && !notes.trim().isEmpty()) ? notes.trim() : null;
        this.totalCost = totalCost;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public static GoodsReceipt create(TenantId tenantId,
                                      BranchId branchId,
                                      SupplierId supplierId,
                                      PurchaseOrderId purchaseOrderId,
                                      String receiptNumber,
                                      String invoiceNumber,
                                      String receivedBy,
                                      Instant receivedAt,
                                      String notes,
                                      Money totalCost) {
        Instant now = Instant.now();
        return new GoodsReceipt(
                GoodsReceiptId.generate(),
                tenantId,
                branchId,
                supplierId,
                purchaseOrderId,
                receiptNumber,
                invoiceNumber,
                receivedBy,
                receivedAt != null ? receivedAt : now,
                notes,
                totalCost,
                now
        );
    }

    public GoodsReceiptId getId() { return id; }
    public TenantId getTenantId() { return tenantId; }
    public BranchId getBranchId() { return branchId; }
    public SupplierId getSupplierId() { return supplierId; }
    public PurchaseOrderId getPurchaseOrderId() { return purchaseOrderId; }
    public String getReceiptNumber() { return receiptNumber; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public String getReceivedBy() { return receivedBy; }
    public Instant getReceivedAt() { return receivedAt; }
    public String getNotes() { return notes; }
    public Money getTotalCost() { return totalCost; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GoodsReceipt that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
