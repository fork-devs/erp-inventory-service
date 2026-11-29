package com.erp.inventory.application.usecase;

import com.erp.inventory.application.dto.command.CreateSupplierCommand;
import com.erp.inventory.application.dto.command.UpdateSupplierCommand;
import com.erp.inventory.application.dto.result.SupplierResult;

import java.util.List;
import java.util.UUID;

public interface SupplierUseCase {
    SupplierResult create(CreateSupplierCommand command);

    SupplierResult getById(UUID supplierId, UUID tenantId);

    List<SupplierResult> listAll(UUID tenantId, boolean includeInactive);

    SupplierResult update(UpdateSupplierCommand command);

    void deactivate(UUID supplierId, UUID tenantId);
}
