package com.erp.inventory.application.service;

import com.erp.inventory.application.dto.command.CreatePurchaseOrderCommand;
import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.PurchaseOrderItemResult;
import com.erp.inventory.application.dto.result.PurchaseOrderResult;
import com.erp.inventory.application.usecase.PurchaseOrderUseCase;
import com.erp.inventory.domain.exception.InvalidPurchaseOrderStateException;
import com.erp.inventory.domain.exception.ProductNotFoundException;
import com.erp.inventory.domain.exception.PurchaseOrderNotFoundException;
import com.erp.inventory.domain.exception.SupplierNotFoundException;
import com.erp.inventory.domain.model.Branch;
import com.erp.inventory.domain.model.PurchaseOrder;
import com.erp.inventory.domain.model.PurchaseOrderItem;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.domain.port.BranchRepositoryPort;
import com.erp.inventory.domain.port.ProductRepositoryPort;
import com.erp.inventory.domain.port.PurchaseOrderRepositoryPort;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PurchaseOrderService implements PurchaseOrderUseCase {

    private final PurchaseOrderRepositoryPort purchaseOrderRepository;
    private final SupplierRepositoryPort supplierRepository;
    private final BranchRepositoryPort branchRepository;
    private final ProductRepositoryPort productRepository;
    private final GoodsReceiptService goodsReceiptService;
    private final UnitOfWork unitOfWork;

    public PurchaseOrderService(PurchaseOrderRepositoryPort purchaseOrderRepository,
                                SupplierRepositoryPort supplierRepository,
                                BranchRepositoryPort branchRepository,
                                ProductRepositoryPort productRepository,
                                GoodsReceiptService goodsReceiptService,
                                UnitOfWork unitOfWork) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
        this.goodsReceiptService = goodsReceiptService;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public PurchaseOrderResult create(CreatePurchaseOrderCommand cmd) {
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
            if (cmd.items() == null || cmd.items().isEmpty()) {
                throw new InvalidPurchaseOrderStateException("Purchase order must contain at least one item");
            }

            String orderNumber = (cmd.orderNumber() != null && !cmd.orderNumber().trim().isEmpty())
                    ? cmd.orderNumber().trim()
                    : "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (purchaseOrderRepository.existsByOrderNumberAndTenantId(orderNumber, tenantId)) {
                throw new InvalidPurchaseOrderStateException("Order number already exists: " + orderNumber);
            }

            List<PurchaseOrderItem> items = cmd.items().stream().map(item -> {
                ProductId productId = new ProductId(item.productId());
                productRepository.findById(productId, tenantId)
                        .orElseThrow(() -> new ProductNotFoundException(item.productId()));
                return PurchaseOrderItem.create(tenantId, productId, item.orderedQuantity(), Money.of(item.unitCost()));
            }).collect(Collectors.toList());

            PurchaseOrder po = PurchaseOrder.create(
                    tenantId,
                    branchId,
                    supplierId,
                    orderNumber,
                    cmd.initialStatus(),
                    cmd.expectedDeliveryDate(),
                    cmd.notes(),
                    items
            );
            return toResult(purchaseOrderRepository.save(po));
        });
    }

    @Override
    public PurchaseOrderResult getById(UUID purchaseOrderId, UUID tenantId) {
        return unitOfWork.callInTransaction(() -> purchaseOrderRepository
                .findById(new PurchaseOrderId(purchaseOrderId), new TenantId(tenantId))
                .map(this::toResult)
                .orElseThrow(() -> new PurchaseOrderNotFoundException(purchaseOrderId)));
    }

    @Override
    public List<PurchaseOrderResult> list(UUID tenantId, UUID branchId, UUID supplierId, PurchaseOrderStatus status) {
        return unitOfWork.callInTransaction(() -> purchaseOrderRepository
                .findByFilters(
                        new TenantId(tenantId),
                        branchId != null ? new BranchId(branchId) : null,
                        supplierId != null ? new SupplierId(supplierId) : null,
                        status
                )
                .stream()
                .map(this::toResult)
                .collect(Collectors.toList()));
    }

    @Override
    public PurchaseOrderResult updateStatus(UUID purchaseOrderId, UUID tenantId, PurchaseOrderStatus targetStatus) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tId = new TenantId(tenantId);
            PurchaseOrderId poId = new PurchaseOrderId(purchaseOrderId);
            PurchaseOrder po = purchaseOrderRepository.findById(poId, tId)
                    .orElseThrow(() -> new PurchaseOrderNotFoundException(purchaseOrderId));
            po.transitionTo(targetStatus);
            return toResult(purchaseOrderRepository.save(po));
        });
    }

    @Override
    public GoodsReceiptResult receive(ReceiveGoodsCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            PurchaseOrderId poId = new PurchaseOrderId(cmd.purchaseOrderId());
            PurchaseOrder po = purchaseOrderRepository.findById(poId, tenantId)
                    .orElseThrow(() -> new PurchaseOrderNotFoundException(cmd.purchaseOrderId()));

            for (ReceiveGoodsCommand.ReceivedItem item : cmd.items()) {
                po.receiveItem(new ProductId(item.productId()), item.quantity());
            }

            GoodsReceiptResult receiptResult = goodsReceiptService.recordReceiptInActiveTransaction(
                    cmd,
                    tenantId,
                    po.getBranchId(),
                    po.getSupplierId(),
                    po.getId()
            );

            purchaseOrderRepository.save(po);
            return receiptResult;
        });
    }

    private PurchaseOrderResult toResult(PurchaseOrder po) {
        List<PurchaseOrderItemResult> itemResults = po.getItems().stream()
                .map(i -> new PurchaseOrderItemResult(
                        i.getId(),
                        i.getProductId().getValue(),
                        i.getOrderedQuantity(),
                        i.getReceivedQuantity(),
                        i.getUnitCost().getAmount(),
                        i.getLineTotal()
                ))
                .collect(Collectors.toList());

        return new PurchaseOrderResult(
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
                po.getUpdatedAt(),
                itemResults
        );
    }
}
