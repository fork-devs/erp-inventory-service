package com.erp.inventory.interfaces.rest.controller;

import com.erp.inventory.application.dto.command.CreateSupplierCommand;
import com.erp.inventory.application.dto.command.UpdateSupplierCommand;
import com.erp.inventory.application.dto.result.SupplierResult;
import com.erp.inventory.application.usecase.SupplierUseCase;
import com.erp.inventory.interfaces.rest.dto.request.CreateSupplierRequest;
import com.erp.inventory.interfaces.rest.dto.request.UpdateSupplierRequest;
import com.erp.inventory.interfaces.rest.dto.response.SupplierResponse;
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
@RequestMapping("/api/v1/inventory/suppliers")
@Tag(name = "Suppliers", description = "Management of automotive spare parts suppliers")
public class SupplierController {

    private final SupplierUseCase supplierUseCase;

    public SupplierController(SupplierUseCase supplierUseCase) {
        this.supplierUseCase = supplierUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Register a new supplier")
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody CreateSupplierRequest request) {
        SupplierResult result = supplierUseCase.create(new CreateSupplierCommand(
                CurrentTenant.id(),
                request.name(),
                request.taxId(),
                request.contactName(),
                request.phone(),
                request.email(),
                request.paymentTerms(),
                request.leadTimeDays()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(result));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "List suppliers for the current tenant")
    public ResponseEntity<List<SupplierResponse>> list(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        List<SupplierResponse> response = supplierUseCase.listAll(CurrentTenant.id(), includeInactive).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{supplierId}")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR', 'TECHNICIAN', 'MECANICO')")
    @Operation(summary = "Get supplier details by ID")
    public ResponseEntity<SupplierResponse> getById(@PathVariable UUID supplierId) {
        return ResponseEntity.ok(toResponse(supplierUseCase.getById(supplierId, CurrentTenant.id())));
    }

    @PutMapping("/{supplierId}")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER', 'SERVICE_ADVISOR', 'ASESOR')")
    @Operation(summary = "Update supplier details")
    public ResponseEntity<SupplierResponse> update(
            @PathVariable UUID supplierId,
            @Valid @RequestBody UpdateSupplierRequest request) {
        SupplierResult result = supplierUseCase.update(new UpdateSupplierCommand(
                CurrentTenant.id(),
                supplierId,
                request.name(),
                request.taxId(),
                request.contactName(),
                request.phone(),
                request.email(),
                request.paymentTerms(),
                request.leadTimeDays()
        ));
        return ResponseEntity.ok(toResponse(result));
    }

    @DeleteMapping("/{supplierId}")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'WORKSHOP_ADMIN', 'ADMIN_TALLER')")
    @Operation(summary = "Deactivate supplier")
    public ResponseEntity<Void> deactivate(@PathVariable UUID supplierId) {
        supplierUseCase.deactivate(supplierId, CurrentTenant.id());
        return ResponseEntity.noContent().build();
    }

    private SupplierResponse toResponse(SupplierResult r) {
        return new SupplierResponse(
                r.id(),
                r.tenantId(),
                r.name(),
                r.taxId(),
                r.contactName(),
                r.phone(),
                r.email(),
                r.paymentTerms(),
                r.leadTimeDays(),
                r.active(),
                r.createdAt(),
                r.updatedAt()
        );
    }
}
