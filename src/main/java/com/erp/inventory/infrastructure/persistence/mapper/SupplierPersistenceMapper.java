package com.erp.inventory.infrastructure.persistence.mapper;

import com.erp.inventory.domain.model.Supplier;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.entity.SupplierJpaEntity;

public final class SupplierPersistenceMapper {
    private SupplierPersistenceMapper() {}

    public static SupplierJpaEntity toEntity(Supplier s) {
        return new SupplierJpaEntity(
                s.getId().getValue(),
                s.getTenantId().getValue(),
                s.getName(),
                s.getTaxId(),
                s.getContactName(),
                s.getPhone(),
                s.getEmail(),
                s.getPaymentTerms(),
                s.getLeadTimeDays(),
                s.isActive(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }

    public static Supplier toDomain(SupplierJpaEntity e) {
        return new Supplier(
                new SupplierId(e.getId()),
                new TenantId(e.getTenantId()),
                e.getName(),
                e.getTaxId(),
                e.getContactName(),
                e.getPhone(),
                e.getEmail(),
                e.getPaymentTerms(),
                e.getLeadTimeDays() != null ? e.getLeadTimeDays() : 1,
                e.isActive(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
