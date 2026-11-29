package com.erp.inventory.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_batches")
public class ProductBatchJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "batch_number", nullable = false, length = 100)
    private String batchNumber;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "remaining_quantity", nullable = false)
    private int remainingQuantity;

    @Column(name = "purchase_price", nullable = false, precision = 14, scale = 4)
    private BigDecimal purchasePrice;

    @Column(name = "expiration_date")
    private Instant expirationDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "supplier_id")
    private UUID supplierId;

    @Column(name = "purchase_order_id")
    private UUID purchaseOrderId;

    @Column(name = "goods_receipt_id")
    private UUID goodsReceiptId;

    @Column(name = "invoice_number", length = 100)
    private String invoiceNumber;

    public ProductBatchJpaEntity() {}

    public ProductBatchJpaEntity(UUID id,
                                 UUID tenantId,
                                 UUID productId,
                                 String batchNumber,
                                 int quantity,
                                 int remainingQuantity,
                                 BigDecimal purchasePrice,
                                 Instant expirationDate,
                                 Instant createdAt) {
        this(id, tenantId, productId, batchNumber, quantity, remainingQuantity,
                purchasePrice, expirationDate, createdAt, null, null, null, null);
    }

    public ProductBatchJpaEntity(UUID id,
                                 UUID tenantId,
                                 UUID productId,
                                 String batchNumber,
                                 int quantity,
                                 int remainingQuantity,
                                 BigDecimal purchasePrice,
                                 Instant expirationDate,
                                 Instant createdAt,
                                 UUID supplierId,
                                 UUID purchaseOrderId,
                                 UUID goodsReceiptId,
                                 String invoiceNumber) {
        this.id = id;
        this.tenantId = tenantId;
        this.productId = productId;
        this.batchNumber = batchNumber;
        this.quantity = quantity;
        this.remainingQuantity = remainingQuantity;
        this.purchasePrice = purchasePrice;
        this.expirationDate = expirationDate;
        this.createdAt = createdAt;
        this.supplierId = supplierId;
        this.purchaseOrderId = purchaseOrderId;
        this.goodsReceiptId = goodsReceiptId;
        this.invoiceNumber = invoiceNumber;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getRemainingQuantity() { return remainingQuantity; }
    public void setRemainingQuantity(int remainingQuantity) { this.remainingQuantity = remainingQuantity; }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }

    public Instant getExpirationDate() { return expirationDate; }
    public void setExpirationDate(Instant expirationDate) { this.expirationDate = expirationDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public UUID getSupplierId() { return supplierId; }
    public void setSupplierId(UUID supplierId) { this.supplierId = supplierId; }

    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public void setPurchaseOrderId(UUID purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }

    public UUID getGoodsReceiptId() { return goodsReceiptId; }
    public void setGoodsReceiptId(UUID goodsReceiptId) { this.goodsReceiptId = goodsReceiptId; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
}
