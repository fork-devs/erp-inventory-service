package com.erp.inventory.application.service;

import com.erp.inventory.application.dto.command.CreateSupplierCommand;
import com.erp.inventory.application.dto.command.UpdateSupplierCommand;
import com.erp.inventory.application.dto.result.SupplierResult;
import com.erp.inventory.application.usecase.SupplierUseCase;
import com.erp.inventory.domain.exception.DuplicateSupplierTaxIdException;
import com.erp.inventory.domain.exception.SupplierNotFoundException;
import com.erp.inventory.domain.model.Supplier;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SupplierService implements SupplierUseCase {
    private final SupplierRepositoryPort supplierRepository;
    private final UnitOfWork unitOfWork;

    public SupplierService(SupplierRepositoryPort supplierRepository, UnitOfWork unitOfWork) {
        this.supplierRepository = supplierRepository;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public SupplierResult create(CreateSupplierCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            String normalizedTaxId = cmd.taxId() != null && !cmd.taxId().trim().isEmpty()
                    ? cmd.taxId().trim()
                    : null;
            if (normalizedTaxId != null && supplierRepository.existsByTaxIdAndTenantId(normalizedTaxId, tenantId)) {
                throw new DuplicateSupplierTaxIdException(normalizedTaxId);
            }

            Supplier supplier = Supplier.create(
                    tenantId,
                    cmd.name(),
                    normalizedTaxId,
                    cmd.contactName(),
                    cmd.phone(),
                    cmd.email(),
                    cmd.paymentTerms(),
                    cmd.leadTimeDays() != null ? cmd.leadTimeDays() : 1
            );
            return toResult(supplierRepository.save(supplier));
        });
    }

    @Override
    public SupplierResult getById(UUID supplierId, UUID tenantId) {
        return unitOfWork.callInTransaction(() -> supplierRepository
                .findById(new SupplierId(supplierId), new TenantId(tenantId))
                .map(this::toResult)
                .orElseThrow(() -> new SupplierNotFoundException(supplierId)));
    }

    @Override
    public List<SupplierResult> listAll(UUID tenantId, boolean includeInactive) {
        return unitOfWork.callInTransaction(() -> supplierRepository
                .findAllByTenantId(new TenantId(tenantId))
                .stream()
                .filter(s -> includeInactive || s.isActive())
                .map(this::toResult)
                .collect(Collectors.toList()));
    }

    @Override
    public SupplierResult update(UpdateSupplierCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            SupplierId supplierId = new SupplierId(cmd.supplierId());
            Supplier supplier = supplierRepository.findById(supplierId, tenantId)
                    .orElseThrow(() -> new SupplierNotFoundException(cmd.supplierId()));

            String normalizedTaxId = cmd.taxId() != null && !cmd.taxId().trim().isEmpty()
                    ? cmd.taxId().trim()
                    : null;
            if (normalizedTaxId != null
                    && supplierRepository.existsByTaxIdAndTenantIdAndIdNot(normalizedTaxId, tenantId, supplierId)) {
                throw new DuplicateSupplierTaxIdException(normalizedTaxId);
            }

            supplier.update(
                    cmd.name(),
                    normalizedTaxId,
                    cmd.contactName(),
                    cmd.phone(),
                    cmd.email(),
                    cmd.paymentTerms(),
                    cmd.leadTimeDays() != null ? cmd.leadTimeDays() : 1
            );
            return toResult(supplierRepository.save(supplier));
        });
    }

    @Override
    public void deactivate(UUID supplierId, UUID tenantId) {
        unitOfWork.runInTransaction(() -> {
            TenantId tId = new TenantId(tenantId);
            SupplierId sId = new SupplierId(supplierId);
            Supplier supplier = supplierRepository.findById(sId, tId)
                    .orElseThrow(() -> new SupplierNotFoundException(supplierId));
            supplier.deactivate();
            supplierRepository.save(supplier);
        });
    }

    private SupplierResult toResult(Supplier s) {
        return new SupplierResult(
                s.getId().getValue(),
                s.getTenantId().getValue(),
                s.getName(),
                s.getTaxId(),
                s.getContactName(),
                s.getPhone(),
                s.getEmail(),
                s.getPaymentTerms(),
                s.getLeadTimeDays(),
                s.isActive(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
