package com.erp.inventory.application;

import com.erp.inventory.application.dto.command.CreateSupplierCommand;
import com.erp.inventory.application.dto.command.UpdateSupplierCommand;
import com.erp.inventory.application.dto.result.SupplierResult;
import com.erp.inventory.application.service.SupplierService;
import com.erp.inventory.domain.exception.DuplicateSupplierTaxIdException;
import com.erp.inventory.domain.model.Supplier;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.TenantId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock
    private SupplierRepositoryPort supplierRepository;

    @Mock
    private UnitOfWork unitOfWork;

    private SupplierService supplierService;
    private final UUID tenantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(unitOfWork.callInTransaction(any())).thenAnswer(invocation -> {
            java.util.function.Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
        lenient().doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(unitOfWork).runInTransaction(any());

        supplierService = new SupplierService(supplierRepository, unitOfWork);
    }

    @Test
    @DisplayName("Should create supplier when taxId is unique")
    void shouldCreateSupplierSuccessfully() {
        CreateSupplierCommand cmd = new CreateSupplierCommand(
                tenantId,
                "Repuestos Bosch Peru SAC",
                "20512345678",
                "Carlos Mendoza",
                "+51 999888777",
                "ventas@boschperu.pe",
                "NET_30",
                3
        );

        when(supplierRepository.existsByTaxIdAndTenantId("20512345678", new TenantId(tenantId))).thenReturn(false);
        when(supplierRepository.save(any(com.erp.inventory.domain.model.Supplier.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SupplierResult result = supplierService.create(cmd);

        assertThat(result.name()).isEqualTo("Repuestos Bosch Peru SAC");
        assertThat(result.taxId()).isEqualTo("20512345678");
        assertThat(result.paymentTerms()).isEqualTo("NET_30");
        assertThat(result.leadTimeDays()).isEqualTo(3);
        assertThat(result.active()).isTrue();
    }

    @Test
    @DisplayName("Should reject duplicate taxId within same tenant")
    void shouldRejectDuplicateTaxId() {
        CreateSupplierCommand cmd = new CreateSupplierCommand(
                tenantId, "Supplier A", "20512345678", null, null, null, "CASH", 1);

        when(supplierRepository.existsByTaxIdAndTenantId("20512345678", new TenantId(tenantId))).thenReturn(true);

        assertThatThrownBy(() -> supplierService.create(cmd))
                .isInstanceOf(DuplicateSupplierTaxIdException.class);
        verify(supplierRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should filter inactive suppliers unless includeInactive is true")
    void shouldFilterInactiveSuppliers() {
        com.erp.inventory.domain.model.Supplier active = com.erp.inventory.domain.model.Supplier.create(
                new TenantId(tenantId), "Active Supplier", "20111111111", null, null, null, "CASH", 1);
        com.erp.inventory.domain.model.Supplier inactive = com.erp.inventory.domain.model.Supplier.create(
                new TenantId(tenantId), "Inactive Supplier", "20222222222", null, null, null, "CASH", 2);
        inactive.deactivate();

        when(supplierRepository.findAllByTenantId(new TenantId(tenantId))).thenReturn(List.of(active, inactive));

        assertThat(supplierService.listAll(tenantId, false)).hasSize(1);
        assertThat(supplierService.listAll(tenantId, true)).hasSize(2);
    }

    @Test
    @DisplayName("Should update supplier details")
    void shouldUpdateSupplier() {
        com.erp.inventory.domain.model.Supplier existing = com.erp.inventory.domain.model.Supplier.create(
                new TenantId(tenantId), "Old Name", "20111111111", null, null, null, "CASH", 1);
        when(supplierRepository.findById(existing.getId(), new TenantId(tenantId))).thenReturn(Optional.of(existing));
        when(supplierRepository.existsByTaxIdAndTenantIdAndIdNot("20111111111", new TenantId(tenantId), existing.getId()))
                .thenReturn(false);
        when(supplierRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SupplierResult updated = supplierService.update(new UpdateSupplierCommand(
                tenantId, existing.getId().getValue(), "New Name", "20111111111",
                "Ana", "+51 987654321", "ana@supplier.pe", "NET_15", 5));

        assertThat(updated.name()).isEqualTo("New Name");
        assertThat(updated.paymentTerms()).isEqualTo("NET_15");
        assertThat(updated.leadTimeDays()).isEqualTo(5);
    }
}
