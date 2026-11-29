package com.erp.inventory.application;

import com.erp.inventory.application.dto.command.CreatePurchaseOrderCommand;
import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.PurchaseOrderResult;
import com.erp.inventory.application.service.GoodsReceiptService;
import com.erp.inventory.application.service.PurchaseOrderService;
import com.erp.inventory.domain.model.Product;
import com.erp.inventory.domain.model.ProductBatch;
import com.erp.inventory.domain.model.PurchaseOrder;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.domain.port.BranchRepositoryPort;
import com.erp.inventory.domain.port.GoodsReceiptRepositoryPort;
import com.erp.inventory.domain.port.ProductBatchRepositoryPort;
import com.erp.inventory.domain.port.ProductRepositoryPort;
import com.erp.inventory.domain.port.PurchaseOrderRepositoryPort;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.Money;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.Sku;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderAndReceiptServiceTest {

    @Mock private PurchaseOrderRepositoryPort purchaseOrderRepository;
    @Mock private GoodsReceiptRepositoryPort goodsReceiptRepository;
    @Mock private SupplierRepositoryPort supplierRepository;
    @Mock private BranchRepositoryPort branchRepository;
    @Mock private ProductRepositoryPort productRepository;
    @Mock private ProductBatchRepositoryPort productBatchRepository;
    @Mock private UnitOfWork unitOfWork;

    private GoodsReceiptService goodsReceiptService;
    private PurchaseOrderService purchaseOrderService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();
    private final UUID supplierId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(unitOfWork.callInTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
        lenient().doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(unitOfWork).runInTransaction(any());

        goodsReceiptService = new GoodsReceiptService(
                goodsReceiptRepository, supplierRepository, branchRepository,
                productRepository, productBatchRepository, unitOfWork);
        purchaseOrderService = new PurchaseOrderService(
                purchaseOrderRepository, supplierRepository, branchRepository,
                productRepository, goodsReceiptService, unitOfWork);
    }

    @Test
    @DisplayName("Should create purchase order and receive partial then remaining items into traceable batches")
    void shouldCreateAndReceivePurchaseOrderPartiallyAndFully() {
        Product product = new Product(
                new ProductId(productId), new TenantId(tenantId), new BranchId(branchId),
                "FILTROS", "Oil Filter", Sku.of("FLT-001"), "Desc",
                Money.of(40.0), 5, true, null, null, List.of());

        when(supplierRepository.existsById(new SupplierId(supplierId), new TenantId(tenantId))).thenReturn(true);
        when(branchRepository.existsById(new BranchId(branchId), new TenantId(tenantId))).thenReturn(true);
        when(productRepository.findById(new ProductId(productId), new TenantId(tenantId))).thenReturn(Optional.of(product));
        when(purchaseOrderRepository.existsByOrderNumberAndTenantId("PO-2026-001", new TenantId(tenantId))).thenReturn(false);
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(productBatchRepository.save(any(ProductBatch.class))).thenAnswer(inv -> inv.getArgument(0));

        PurchaseOrderResult po = purchaseOrderService.create(new CreatePurchaseOrderCommand(
                tenantId, branchId, supplierId, "PO-2026-001", PurchaseOrderStatus.SENT,
                null, "Urgent restock",
                List.of(new CreatePurchaseOrderCommand.Item(productId, 20, BigDecimal.valueOf(18.50)))
        ));

        assertThat(po.status()).isEqualTo("SENT");
        assertThat(po.totalAmount()).isEqualByComparingTo("370.00");

        // Reconstruct domain PO for receive call
        PurchaseOrder domainPo = new PurchaseOrder(
                new com.erp.inventory.domain.valueobject.PurchaseOrderId(po.id()),
                new TenantId(tenantId), new BranchId(branchId), new SupplierId(supplierId),
                "PO-2026-001", PurchaseOrderStatus.SENT, null, "Urgent restock",
                Money.of(370.0), po.createdAt(), po.updatedAt(),
                List.of(com.erp.inventory.domain.model.PurchaseOrderItem.create(
                        new TenantId(tenantId), new ProductId(productId), 20, Money.of(18.50)))
        );
        when(purchaseOrderRepository.findById(domainPo.getId(), new TenantId(tenantId))).thenReturn(Optional.of(domainPo));

        GoodsReceiptResult partialGrn = purchaseOrderService.receive(new ReceiveGoodsCommand(
                tenantId, null, null, po.id(), "GRN-001", "F001-0004521",
                "warehouse-user", null, "First partial delivery",
                List.of(new ReceiveGoodsCommand.ReceivedItem(
                        productId, "LOT-PO-1", 12, BigDecimal.valueOf(18.50), null))
        ));

        assertThat(partialGrn.purchaseOrderId()).isEqualTo(po.id());
        assertThat(partialGrn.invoiceNumber()).isEqualTo("F001-0004521");
        assertThat(partialGrn.createdBatches()).hasSize(1);
        assertThat(partialGrn.createdBatches().get(0).supplierId()).isEqualTo(supplierId);
        assertThat(partialGrn.createdBatches().get(0).purchaseOrderId()).isEqualTo(po.id());
        assertThat(partialGrn.createdBatches().get(0).goodsReceiptId()).isEqualTo(partialGrn.id());
        assertThat(partialGrn.createdBatches().get(0).invoiceNumber()).isEqualTo("F001-0004521");
        assertThat(domainPo.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);

        // Receive remaining 8 units
        purchaseOrderService.receive(new ReceiveGoodsCommand(
                tenantId, null, null, po.id(), "GRN-002", "F001-0004599",
                "warehouse-user", null, "Final delivery",
                List.of(new ReceiveGoodsCommand.ReceivedItem(
                        productId, "LOT-PO-2", 8, BigDecimal.valueOf(19.00), null))
        ));
        assertThat(domainPo.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
    }

    @Test
    @DisplayName("Should register direct goods receipt without purchase order")
    void shouldRegisterDirectReceiptWithoutPo() {
        Product product = new Product(
                new ProductId(productId), new TenantId(tenantId), new BranchId(branchId),
                "LUBRICANTES", "Synthetic Oil", Sku.of("OIL-001"), "Desc",
                Money.of(55.0), 5, true, null, null, List.of());

        when(supplierRepository.existsById(new SupplierId(supplierId), new TenantId(tenantId))).thenReturn(true);
        when(branchRepository.existsById(new BranchId(branchId), new TenantId(tenantId))).thenReturn(true);
        when(productRepository.findById(new ProductId(productId), new TenantId(tenantId))).thenReturn(Optional.of(product));
        when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(productBatchRepository.save(any(ProductBatch.class))).thenAnswer(inv -> inv.getArgument(0));

        GoodsReceiptResult directGrn = goodsReceiptService.registerDirectReceipt(new ReceiveGoodsCommand(
                tenantId, branchId, supplierId, null, null, "B001-99881",
                "advisor-1", null, "Emergency counter purchase",
                List.of(new ReceiveGoodsCommand.ReceivedItem(
                        productId, "LOT-DIRECT-1", 6, BigDecimal.valueOf(31.00), null))
        ));

        assertThat(directGrn.purchaseOrderId()).isNull();
        assertThat(directGrn.invoiceNumber()).isEqualTo("B001-99881");
        assertThat(directGrn.totalCost()).isEqualByComparingTo("186.00");
        assertThat(directGrn.createdBatches()).hasSize(1);
        assertThat(directGrn.createdBatches().get(0).supplierId()).isEqualTo(supplierId);
        assertThat(directGrn.createdBatches().get(0).purchaseOrderId()).isNull();
        assertThat(directGrn.createdBatches().get(0).goodsReceiptId()).isEqualTo(directGrn.id());
    }
}
