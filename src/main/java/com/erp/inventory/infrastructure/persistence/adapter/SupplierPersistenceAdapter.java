package com.erp.inventory.infrastructure.persistence.adapter;

import com.erp.inventory.domain.model.Supplier;
import com.erp.inventory.domain.port.SupplierRepositoryPort;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.mapper.SupplierPersistenceMapper;
import com.erp.inventory.infrastructure.persistence.repository.SpringDataSupplierRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class SupplierPersistenceAdapter implements SupplierRepositoryPort {
    private final SpringDataSupplierRepository repo;

    public SupplierPersistenceAdapter(SpringDataSupplierRepository repo) {
        this.repo = repo;
    }

    @Override
    public Supplier save(Supplier supplier) {
        return SupplierPersistenceMapper.toDomain(
                repo.save(SupplierPersistenceMapper.toEntity(supplier))
        );
    }

    @Override
    public Optional<Supplier> findById(SupplierId id, TenantId tenantId) {
        return repo.findByIdAndTenantId(id.getValue(), tenantId.getValue())
                .map(SupplierPersistenceMapper::toDomain);
    }

    @Override
    public List<Supplier> findAllByTenantId(TenantId tenantId) {
        return repo.findAllByTenantId(tenantId.getValue()).stream()
                .map(SupplierPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByTaxIdAndTenantId(String taxId, TenantId tenantId) {
        return repo.existsByTaxIdAndTenantId(taxId, tenantId.getValue());
    }

    @Override
    public boolean existsByTaxIdAndTenantIdAndIdNot(String taxId, TenantId tenantId, SupplierId id) {
        return repo.existsByTaxIdAndTenantIdAndIdNot(taxId, tenantId.getValue(), id.getValue());
    }

    @Override
    public boolean existsById(SupplierId id, TenantId tenantId) {
        return repo.existsByIdAndTenantId(id.getValue(), tenantId.getValue());
    }
}
