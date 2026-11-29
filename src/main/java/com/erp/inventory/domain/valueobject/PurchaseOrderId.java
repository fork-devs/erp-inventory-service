package com.erp.inventory.domain.valueobject;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Value object representing a purchase order identifier. */
public final class PurchaseOrderId implements Serializable {
    private static final UUID NIL_UUID = new UUID(0L, 0L);
    private final UUID value;

    public PurchaseOrderId(UUID value) {
        if (value == null || NIL_UUID.equals(value)) {
            throw new IllegalArgumentException("PurchaseOrderId cannot be null or nil");
        }
        this.value = value;
    }

    public static PurchaseOrderId generate() {
        return new PurchaseOrderId(UUID.randomUUID());
    }

    public static PurchaseOrderId fromString(String value) {
        return new PurchaseOrderId(UUID.fromString(value));
    }

    public UUID getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PurchaseOrderId that)) return false;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
