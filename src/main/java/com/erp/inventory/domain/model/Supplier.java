package com.erp.inventory.domain.model;

import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** Domain aggregate representing an automotive parts supplier. */
public class Supplier implements Serializable {
    private final SupplierId id;
    private final TenantId tenantId;
    private String name;
    private String taxId;
    private String contactName;
    private String phone;
    private String email;
    private String paymentTerms;
    private int leadTimeDays;
    private boolean active;
    private final Instant createdAt;
    private Instant updatedAt;

    public Supplier(SupplierId id,
                    TenantId tenantId,
                    String name,
                    String taxId,
                    String contactName,
                    String phone,
                    String email,
                    String paymentTerms,
                    int leadTimeDays,
                    boolean active,
                    Instant createdAt,
                    Instant updatedAt) {
        if (id == null || tenantId == null) {
            throw new IllegalArgumentException("Required supplier fields cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier name cannot be empty");
        }
        if (leadTimeDays < 0) {
            throw new IllegalArgumentException("Lead time days cannot be negative");
        }
        this.id = id;
        this.tenantId = tenantId;
        this.name = name.trim();
        this.taxId = normalizeOptional(taxId);
        this.contactName = normalizeOptional(contactName);
        this.phone = normalizeOptional(phone);
        this.email = normalizeOptional(email);
        this.paymentTerms = (paymentTerms != null && !paymentTerms.trim().isEmpty()) ? paymentTerms.trim() : "CASH";
        this.leadTimeDays = leadTimeDays;
        this.active = active;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public static Supplier create(TenantId tenantId,
                                  String name,
                                  String taxId,
                                  String contactName,
                                  String phone,
                                  String email,
                                  String paymentTerms,
                                  int leadTimeDays) {
        Instant now = Instant.now();
        return new Supplier(
                SupplierId.generate(),
                tenantId,
                name,
                taxId,
                contactName,
                phone,
                email,
                paymentTerms,
                leadTimeDays,
                true,
                now,
                now
        );
    }

    public void update(String name,
                       String taxId,
                       String contactName,
                       String phone,
                       String email,
                       String paymentTerms,
                       int leadTimeDays) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier name cannot be empty");
        }
        if (leadTimeDays < 0) {
            throw new IllegalArgumentException("Lead time days cannot be negative");
        }
        this.name = name.trim();
        this.taxId = normalizeOptional(taxId);
        this.contactName = normalizeOptional(contactName);
        this.phone = normalizeOptional(phone);
        this.email = normalizeOptional(email);
        this.paymentTerms = (paymentTerms != null && !paymentTerms.trim().isEmpty()) ? paymentTerms.trim() : "CASH";
        this.leadTimeDays = leadTimeDays;
        this.updatedAt = Instant.now();
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = Instant.now();
    }

    private static String normalizeOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public SupplierId getId() { return id; }
    public TenantId getTenantId() { return tenantId; }
    public String getName() { return name; }
    public String getTaxId() { return taxId; }
    public String getContactName() { return contactName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getPaymentTerms() { return paymentTerms; }
    public int getLeadTimeDays() { return leadTimeDays; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Supplier s)) return false;
        return Objects.equals(id, s.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
