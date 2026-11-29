package com.erp.inventory.domain.valueobject;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Value object representing a supplier identifier. */
public final class SupplierId implements Serializable {
    private static final UUID NIL_UUID = new UUID(0L, 0L);
    private final UUID value;

    public SupplierId(UUID value) {
        if (value == null || NIL_UUID.equals(value)) {
            throw new IllegalArgumentException("SupplierId cannot be null or nil");
        }
        this.value = value;
    }

    public static SupplierId generate() {
        return new SupplierId(UUID.randomUUID());
    }

    public static SupplierId fromString(String value) {
        return new SupplierId(UUID.fromString(value));
    }

    public UUID getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SupplierId that)) return false;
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
