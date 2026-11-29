package com.erp.inventory.application.service;

import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.ProductBatchResult;
import com.erp.inventory.application.usecase.GoodsReceiptUseCase;
import com.erp.inventory.domain.exception.GoodsReceiptNotFoundException;
import com.erp.inventory.domain.exception.InvalidBatchException;
import com.erp.inventory.domain.exception.ProductNotFoundException;
import com.erp.inventory.domain.exception.SupplierNotFoundException;
import com.erp.inventory.domain.model.Branch;
import com.erp.inventory.domain.model.GoodsReceipt;
import com.erp.inventory.domain.model.ProductBatch;
import com.erp.inventory.domain.port.BranchRepositoryPort;
import com.erp.inventory.domain.port.GoodsReceiptRepositoryPort;
import com.erp.inventory.domain.port.ProductBatchRepositoryPort;
import com.erp.inventory.domain.port.ProductRepositoryPort;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.GoodsReceiptId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GoodsReceiptService implements GoodsReceiptUseCase {

    private final GoodsReceiptRepositoryPort goodsReceiptRepository;
    private final SupplierRepositoryPort supplierRepository;
    private final BranchRepositoryPort branchRepository;
    private final ProductRepositoryPort productRepository;
    private final ProductBatchRepositoryPort productBatchRepository;
    private final UnitOfWork unitOfWork;

    public GoodsReceiptService(GoodsReceiptRepositoryPort goodsReceiptRepository,
                               SupplierRepositoryPort supplierRepository,
                               BranchRepositoryPort branchRepository,
                               ProductRepositoryPort productRepository,
                               ProductBatchRepositoryPort productBatchRepository,
                               UnitOfWork unitOfWork) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.supplierRepository = supplierRepository;
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
        this.productBatchRepository = productBatchRepository;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public GoodsReceiptResult registerDirectReceipt(ReceiveGoodsCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            BranchId branchId = new BranchId(cmd.branchId());
            SupplierId supplierId = new SupplierId(cmd.supplierId());
            if (!supplierRepository.existsById(supplierId, tenantId)) {
                throw new SupplierNotFoundException(cmd.supplierId());
            }
            if (!branchRepository.existsById(branchId, tenantId)) {
                branchRepository.save(Branch.createWithId(
                        branchId, tenantId, "Branch " + branchId.getValue().toString().substring(0, 8), null));
            }
            return recordReceiptInActiveTransaction(cmd, tenantId, branchId, supplierId, null);
        });
    }

    /** Records a goods receipt and creates FIFO batches inside an already active UnitOfWork transaction. */
    GoodsReceiptResult recordReceiptInActiveTransaction(ReceiveGoodsCommand cmd,
                                                        TenantId tenantId,
                                                        BranchId branchId,
                                                        SupplierId supplierId,
                                                        PurchaseOrderId purchaseOrderId) {
        if (cmd.items() == null || cmd.items().isEmpty()) {
            throw new IllegalArgumentException("Goods receipt must contain at least one item");
        }

        String receiptNumber = (cmd.receiptNumber() != null && !cmd.receiptNumber().trim().isEmpty())
                ? cmd.receiptNumber().trim()
                : "GRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        if (goodsReceiptRepository.existsByReceiptNumberAndTenantId(receiptNumber, tenantId)) {
            throw new InvalidBatchException("Goods receipt number already exists: " + receiptNumber);
        }

        BigDecimal totalCost = cmd.items().stream()
                .map(i -> i.purchasePrice().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        GoodsReceipt receipt = GoodsReceipt.create(
                tenantId,
                branchId,
                supplierId,
                purchaseOrderId,
                receiptNumber,
                cmd.invoiceNumber(),
                cmd.receivedBy(),
                cmd.receivedAt(),
                cmd.notes(),
                Money.of(totalCost)
        );
        GoodsReceipt savedReceipt = goodsReceiptRepository.save(receipt);

        List<ProductBatchResult> createdBatches = new ArrayList<>();
        for (ReceiveGoodsCommand.ReceivedItem item : cmd.items()) {
            ProductId productId = new ProductId(item.productId());
            productRepository.findById(productId, tenantId)
                    .orElseThrow(() -> new ProductNotFoundException(item.productId()));

            if (productBatchRepository.findByProductIdAndBatchNumber(productId, item.batchNumber(), tenantId).isPresent()) {
                throw new InvalidBatchException("Batch number already exists for product: " + item.batchNumber());
            }

            ProductBatch batch = ProductBatch.createWithTraceability(
                    tenantId,
                    productId,
                    item.batchNumber(),
                    item.quantity(),
                    Money.of(item.purchasePrice()),
                    item.expirationDate(),
                    supplierId.getValue(),
                    purchaseOrderId != null ? purchaseOrderId.getValue() : null,
                    savedReceipt.getId().getValue(),
                    savedReceipt.getInvoiceNumber()
            );
            ProductBatch savedBatch = productBatchRepository.save(batch);
            createdBatches.add(toBatchResult(savedBatch));
        }

        return toResult(savedReceipt, createdBatches);
    }

    @Override
    public GoodsReceiptResult getById(UUID goodsReceiptId, UUID tenantId) {
        return unitOfWork.callInTransaction(() -> goodsReceiptRepository
                .findById(new GoodsReceiptId(goodsReceiptId), new TenantId(tenantId))
                .map(grn -> toResult(grn, List.of()))
                .orElseThrow(() -> new GoodsReceiptNotFoundException(goodsReceiptId)));
    }

    @Override
    public List<GoodsReceiptResult> list(UUID tenantId, UUID branchId, UUID supplierId, UUID purchaseOrderId, String invoiceNumber) {
        return unitOfWork.callInTransaction(() -> goodsReceiptRepository
                .findByFilters(
                        new TenantId(tenantId),
                        branchId != null ? new BranchId(branchId) : null,
                        supplierId != null ? new SupplierId(supplierId) : null,
                        purchaseOrderId != null ? new PurchaseOrderId(purchaseOrderId) : null,
                        invoiceNumber
                )
                .stream()
                .map(grn -> toResult(grn, List.of()))
                .collect(Collectors.toList()));
    }

    private GoodsReceiptResult toResult(GoodsReceipt g, List<ProductBatchResult> batches) {
        return new GoodsReceiptResult(
                g.getId().getValue(),
                g.getTenantId().getValue(),
                g.getBranchId().getValue(),
                g.getSupplierId().getValue(),
                g.getPurchaseOrderId() != null ? g.getPurchaseOrderId().getValue() : null,
                g.getReceiptNumber(),
                g.getInvoiceNumber(),
                g.getReceivedBy(),
                g.getReceivedAt(),
                g.getNotes(),
                g.getTotalCost().getAmount(),
                g.getCreatedAt(),
                batches
        );
    }

    private ProductBatchResult toBatchResult(ProductBatch b) {
        return new ProductBatchResult(
                b.getId().getValue(),
                b.getBatchNumber(),
                b.getQuantity(),
                b.getRemainingQuantity(),
                b.getPurchasePrice().getAmount(),
                b.getExpirationDate(),
                b.getCreatedAt(),
                b.getSupplierId(),
                b.getPurchaseOrderId(),
                b.getGoodsReceiptId(),
                b.getInvoiceNumber()
        );
    }
}
