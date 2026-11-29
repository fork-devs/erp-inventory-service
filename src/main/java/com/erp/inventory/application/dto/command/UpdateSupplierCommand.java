package com.erp.inventory.application.dto.command;

import java.util.UUID;

public record UpdateSupplierCommand(
        UUID tenantId,
        UUID supplierId,
        String name,
        String taxId,
        String contactName,
        String phone,
        String email,
        String paymentTerms,
        Integer leadTimeDays
) {}
