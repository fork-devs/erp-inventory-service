package com.erp.inventory.interfaces.rest.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSupplierRequest(
        @NotBlank(message = "Supplier name is required")
        @Size(max = 255, message = "Supplier name cannot exceed 255 characters")
        String name,

        @Size(max = 50, message = "Tax ID cannot exceed 50 characters")
        String taxId,

        @Size(max = 150, message = "Contact name cannot exceed 150 characters")
        String contactName,

        @Size(max = 50, message = "Phone cannot exceed 50 characters")
        String phone,

        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String email,

        @Size(max = 50, message = "Payment terms cannot exceed 50 characters")
        String paymentTerms,

        @Min(value = 0, message = "Lead time days cannot be negative")
        Integer leadTimeDays
) {}
