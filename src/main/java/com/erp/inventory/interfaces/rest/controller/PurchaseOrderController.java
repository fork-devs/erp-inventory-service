package com.erp.inventory.interfaces.rest.controller;

import com.erp.inventory.application.dto.command.CreatePurchaseOrderCommand;
import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.PurchaseOrderResult;
import com.erp.inventory.application.usecase.PurchaseOrderUseCase;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.interfaces.rest.dto.request.CreatePurchaseOrderRequest;
import com.erp.inventory.interfaces.rest.dto.request.ReceivePurchaseOrderRequest;
import com.erp.inventory.interfaces.rest.dto.request.UpdatePurchaseOrderStatusRequest;
import com.erp.inventory.interfaces.rest.dto.response.GoodsReceiptResponse;
import com.erp.inventory.interfaces.rest.dto.response.PurchaseOrderItemResponse;
import com.erp.inventory.interfaces.rest.dto.response.PurchaseOrderResponse;
import com.erp.inventory.interfaces.rest.support.CurrentTenant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/inventory/purchase-orders")
@Tag(name = "Purchase Orders", description = "Supplier purchase orders and goods reception into FIFO batches")
public class PurchaseOrderController {

    private final PurchaseOrderUseCase purchaseOrderUseCase;

    public PurchaseOrderController(PurchaseOrderUseCase purchaseOrderUseCase) {
        this.purchaseOrderUseCase = purchaseOrderUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Create a purchase order for a supplier")
    public ResponseEntity<PurchaseOrderResponse> create(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        List<CreatePurchaseOrderCommand.Item> items = request.items().stream()
                .map(i -> new CreatePurchaseOrderCommand.Item(i.productId(), i.orderedQuantity(), i.unitCost()))
                .collect(Collectors.toList());

        PurchaseOrderResult result = purchaseOrderUseCase.create(new CreatePurchaseOrderCommand(
                CurrentTenant.id(),
                request.branchId(),
                request.supplierId(),
                request.orderNumber(),
                request.initialStatus(),
                request.expectedDeliveryDate(),
                request.notes(),
                items
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(result));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "List purchase orders with optional filters")
    public ResponseEntity<List<PurchaseOrderResponse>> list(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) PurchaseOrderStatus status) {
        List<PurchaseOrderResponse> response = purchaseOrderUseCase
                .list(CurrentTenant.id(), branchId, supplierId, status)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{purchaseOrderId}")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "Get purchase order details by ID")
    public ResponseEntity<PurchaseOrderResponse> getById(@PathVariable UUID purchaseOrderId) {
        return ResponseEntity.ok(toResponse(purchaseOrderUseCase.getById(purchaseOrderId, CurrentTenant.id())));
    }

    @PatchMapping("/{purchaseOrderId}/status")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Update purchase order status (SENT or CANCELLED)")
    public ResponseEntity<PurchaseOrderResponse> updateStatus(
            @PathVariable UUID purchaseOrderId,
            @Valid @RequestBody UpdatePurchaseOrderStatusRequest request) {
        PurchaseOrderResult result = purchaseOrderUseCase.updateStatus(
                purchaseOrderId, CurrentTenant.id(), request.status());
        return ResponseEntity.ok(toResponse(result));
    }

    @PostMapping("/{purchaseOrderId}/receive")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Receive items from a purchase order, record supplier invoice (GRN), and create FIFO batches")
    public ResponseEntity<GoodsReceiptResponse> receive(
            @PathVariable UUID purchaseOrderId,
            @Valid @RequestBody ReceivePurchaseOrderRequest request) {
        ReceiveGoodsCommand command = new ReceiveGoodsCommand(
                CurrentTenant.id(),
                null,
                null,
                purchaseOrderId,
                request.receiptNumber(),
                request.invoiceNumber(),
                request.receivedBy(),
                request.receivedAt(),
                request.notes(),
                GoodsReceiptController.toReceivedItems(request.items())
        );
        GoodsReceiptResult result = purchaseOrderUseCase.receive(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(GoodsReceiptController.toResponse(result));
    }

    private PurchaseOrderResponse toResponse(PurchaseOrderResult r) {
        List<PurchaseOrderItemResponse> itemResponses = r.items().stream()
                .map(i -> new PurchaseOrderItemResponse(
                        i.id(),
                        i.productId(),
                        i.orderedQuantity(),
                        i.receivedQuantity(),
                        i.unitCost(),
                        i.lineTotal()
                ))
                .collect(Collectors.toList());

        return new PurchaseOrderResponse(
                r.id(),
                r.tenantId(),
                r.branchId(),
                r.supplierId(),
                r.orderNumber(),
                r.status(),
                r.expectedDeliveryDate(),
                r.notes(),
                r.totalAmount(),
                r.createdAt(),
                r.updatedAt(),
                itemResponses
        );
    }
}
