package com.erp.inventory.interfaces.rest.controller;

import com.erp.inventory.application.dto.command.ReceiveGoodsCommand;
import com.erp.inventory.application.dto.result.GoodsReceiptResult;
import com.erp.inventory.application.dto.result.ProductBatchResult;
import com.erp.inventory.application.usecase.GoodsReceiptUseCase;
import com.erp.inventory.interfaces.rest.dto.request.CreateGoodsReceiptRequest;
import com.erp.inventory.interfaces.rest.dto.request.ReceivePurchaseOrderRequest;
import com.erp.inventory.interfaces.rest.dto.response.GoodsReceiptResponse;
import com.erp.inventory.interfaces.rest.dto.response.ProductBatchResponse;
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
@RequestMapping("/api/v1/inventory/receipts")
@Tag(name = "Goods Receipts", description = "Supplier invoice receipts (GRN) and direct batch intake")
public class GoodsReceiptController {

    private final GoodsReceiptUseCase goodsReceiptUseCase;

    public GoodsReceiptController(GoodsReceiptUseCase goodsReceiptUseCase) {
        this.goodsReceiptUseCase = goodsReceiptUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Register a direct goods receipt (without prior purchase order) and create FIFO batches")
    public ResponseEntity<GoodsReceiptResponse> registerDirect(@Valid @RequestBody CreateGoodsReceiptRequest request) {
        ReceiveGoodsCommand command = new ReceiveGoodsCommand(
                CurrentTenant.id(),
                request.branchId(),
                request.supplierId(),
                null,
                request.receiptNumber(),
                request.invoiceNumber(),
                request.receivedBy(),
                request.receivedAt(),
                request.notes(),
                toReceivedItems(request.items())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(goodsReceiptUseCase.registerDirectReceipt(command)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "List goods receipts with optional filters")
    public ResponseEntity<List<GoodsReceiptResponse>> list(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) UUID purchaseOrderId,
            @RequestParam(required = false) String invoiceNumber) {
        List<GoodsReceiptResponse> response = goodsReceiptUseCase
                .list(CurrentTenant.id(), branchId, supplierId, purchaseOrderId, invoiceNumber)
                .stream()
                .map(GoodsReceiptController::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{receiptId}")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "Get goods receipt details by ID")
    public ResponseEntity<GoodsReceiptResponse> getById(@PathVariable UUID receiptId) {
        return ResponseEntity.ok(toResponse(goodsReceiptUseCase.getById(receiptId, CurrentTenant.id())));
    }

    static List<ReceiveGoodsCommand.ReceivedItem> toReceivedItems(List<ReceivePurchaseOrderRequest.ReceivedItemRequest> items) {
        return items.stream()
                .map(i -> new ReceiveGoodsCommand.ReceivedItem(
                        i.productId(),
                        i.batchNumber(),
                        i.quantity(),
                        i.purchasePrice(),
                        i.expirationDate()
                ))
                .collect(Collectors.toList());
    }

    static GoodsReceiptResponse toResponse(GoodsReceiptResult r) {
        List<ProductBatchResponse> batches = r.createdBatches() != null
                ? r.createdBatches().stream().map(GoodsReceiptController::toBatchResponse).collect(Collectors.toList())
                : List.of();
        return new GoodsReceiptResponse(
                r.id(),
                r.tenantId(),
                r.branchId(),
                r.supplierId(),
                r.purchaseOrderId(),
                r.receiptNumber(),
                r.invoiceNumber(),
                r.receivedBy(),
                r.receivedAt(),
                r.notes(),
                r.totalCost(),
                r.createdAt(),
                batches
        );
    }

    private static ProductBatchResponse toBatchResponse(ProductBatchResult b) {
        return new ProductBatchResponse(
                b.id(),
                b.batchNumber(),
                b.quantity(),
                b.remainingQuantity(),
                b.purchasePrice(),
                b.expirationDate(),
                b.createdAt(),
                b.supplierId(),
                b.purchaseOrderId(),
                b.goodsReceiptId(),
                b.invoiceNumber()
        );
    }
}
