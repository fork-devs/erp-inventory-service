package com.erp.inventory.domain.valueobject;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Value object representing a goods receipt identifier. */
public final class GoodsReceiptId implements Serializable {
    private static final UUID NIL_UUID = new UUID(0L, 0L);
    private final UUID value;

    public GoodsReceiptId(UUID value) {
        if (value == null || NIL_UUID.equals(value)) {
            throw new IllegalArgumentException("GoodsReceiptId cannot be null or nil");
        }
        this.value = value;
    }

    public static GoodsReceiptId generate() {
        return new GoodsReceiptId(UUID.randomUUID());
    }

    public static GoodsReceiptId fromString(String value) {
        return new GoodsReceiptId(UUID.fromString(value));
    }

    public UUID getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GoodsReceiptId that)) return false;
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
