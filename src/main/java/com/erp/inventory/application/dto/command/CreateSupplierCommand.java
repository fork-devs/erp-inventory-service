package com.erp.inventory.application.dto.command;

import java.util.UUID;

public record CreateSupplierCommand(
        UUID tenantId,
        String name,
        String taxId,
        String contactName,
        String phone,
        String email,
        String paymentTerms,
        Integer leadTimeDays
) {}
