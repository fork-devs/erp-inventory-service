package com.erp.inventory.domain.model;

import com.erp.inventory.domain.exception.InvalidBatchException;
import com.erp.inventory.domain.valueobject.BatchId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class ProductBatch implements Serializable {
    private final BatchId id;
    private final TenantId tenantId;
    private final ProductId productId;
    private final String batchNumber;
    private final int quantity;
    private int remainingQuantity;
    private final Money purchasePrice;
    private final Instant expirationDate;
    private final Instant createdAt;
    private final UUID supplierId;
    private final UUID purchaseOrderId;
    private final UUID goodsReceiptId;
    private final String invoiceNumber;

    public ProductBatch(BatchId id,
                        TenantId tenantId,
                        ProductId productId,
                        String batchNumber,
                        int quantity,
                        int remainingQuantity,
                        Money purchasePrice,
                        Instant expirationDate,
                        Instant createdAt) {
        this(id, tenantId, productId, batchNumber, quantity, remainingQuantity,
                purchasePrice, expirationDate, createdAt, null, null, null, null);
    }

    public ProductBatch(BatchId id,
                        TenantId tenantId,
                        ProductId productId,
                        String batchNumber,
                        int quantity,
                        int remainingQuantity,
                        Money purchasePrice,
                        Instant expirationDate,
                        Instant createdAt,
                        UUID supplierId,
                        UUID purchaseOrderId,
                        UUID goodsReceiptId,
                        String invoiceNumber) {
        if (id == null || tenantId == null || productId == null || purchasePrice == null) {
            throw new IllegalArgumentException("Required fields cannot be null");
        }
        if (batchNumber == null || batchNumber.trim().isEmpty()) {
            throw new InvalidBatchException("Batch number cannot be empty");
        }
        if (quantity <= 0) {
            throw new InvalidBatchException("Batch quantity must be greater than zero");
        }
        if (remainingQuantity < 0 || remainingQuantity > quantity) {
            throw new InvalidBatchException("Remaining quantity must be between 0 and " + quantity);
        }
        this.id = id;
        this.tenantId = tenantId;
        this.productId = productId;
        this.batchNumber = batchNumber.trim();
        this.quantity = quantity;
        this.remainingQuantity = remainingQuantity;
        this.purchasePrice = purchasePrice;
        this.expirationDate = expirationDate;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.supplierId = supplierId;
        this.purchaseOrderId = purchaseOrderId;
        this.goodsReceiptId = goodsReceiptId;
        this.invoiceNumber = (invoiceNumber != null && !invoiceNumber.trim().isEmpty()) ? invoiceNumber.trim() : null;
    }

    public static ProductBatch create(TenantId tenantId,
                                      ProductId productId,
                                      String batchNumber,
                                      int quantity,
                                      Money purchasePrice,
                                      Instant expirationDate) {
        return createWithTraceability(tenantId, productId, batchNumber, quantity, purchasePrice, expirationDate,
                null, null, null, null);
    }

    /** Creates a product batch linked to supplier, purchase order, and/or goods receipt invoice. */
    public static ProductBatch createWithTraceability(TenantId tenantId,
                                                      ProductId productId,
                                                      String batchNumber,
                                                      int quantity,
                                                      Money purchasePrice,
                                                      Instant expirationDate,
                                                      UUID supplierId,
                                                      UUID purchaseOrderId,
                                                      UUID goodsReceiptId,
                                                      String invoiceNumber) {
        return new ProductBatch(
                BatchId.generate(),
                tenantId,
                productId,
                batchNumber,
                quantity,
                quantity,
                purchasePrice,
                expirationDate,
                Instant.now(),
                supplierId,
                purchaseOrderId,
                goodsReceiptId,
                invoiceNumber
        );
    }

    public void consume(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Consumed amount must be greater than zero");
        }
        if (amount > remainingQuantity) {
            throw new InvalidBatchException("Cannot consume " + amount + " units; only " + remainingQuantity + " available in batch");
        }
        this.remainingQuantity -= amount;
    }

    public boolean isAvailable() {
        return remainingQuantity > 0;
    }

    public BatchId getId() {
        return id;
    }

    public TenantId getTenantId() {
        return tenantId;
    }

    public ProductId getProductId() {
        return productId;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public Money getPurchasePrice() {
        return purchasePrice;
    }

    public Instant getExpirationDate() {
        return expirationDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public UUID getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public UUID getGoodsReceiptId() {
        return goodsReceiptId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductBatch that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
