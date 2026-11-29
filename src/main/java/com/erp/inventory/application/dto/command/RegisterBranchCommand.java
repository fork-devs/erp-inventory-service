package com.erp.inventory.application.dto.command;

import java.util.UUID;

public record RegisterBranchCommand(
        UUID id,
        UUID tenantId,
        String name,
        String address
) {
    public RegisterBranchCommand(UUID tenantId, String name, String address) {
        this(null, tenantId, name, address);
    }
}
