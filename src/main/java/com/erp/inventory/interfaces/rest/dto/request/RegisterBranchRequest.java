package com.erp.inventory.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record RegisterBranchRequest(
        UUID id,
        @NotBlank(message = "{validation.inventory.branch.name.not-blank}")
        String name,
        String address
) {}
