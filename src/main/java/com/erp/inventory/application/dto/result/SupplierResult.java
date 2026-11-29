package com.erp.inventory.application.dto.result;

import java.time.Instant;
import java.util.UUID;

public record SupplierResult(
        UUID id,
        UUID tenantId,
        String name,
        String taxId,
        String contactName,
        String phone,
        String email,
        String paymentTerms,
        Integer leadTimeDays,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {}
