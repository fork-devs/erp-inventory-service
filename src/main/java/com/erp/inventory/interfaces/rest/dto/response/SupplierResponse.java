package com.erp.inventory.interfaces.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record SupplierResponse(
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
