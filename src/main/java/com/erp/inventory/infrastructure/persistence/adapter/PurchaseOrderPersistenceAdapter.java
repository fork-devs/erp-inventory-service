package com.erp.inventory.infrastructure.persistence.adapter;

import com.erp.inventory.domain.model.PurchaseOrder;
import com.erp.inventory.domain.model.PurchaseOrderStatus;
import com.erp.inventory.domain.port.PurchaseOrderRepositoryPort;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderItemJpaEntity;
import com.erp.inventory.infrastructure.persistence.entity.PurchaseOrderJpaEntity;
import com.erp.inventory.infrastructure.persistence.mapper.PurchaseOrderPersistenceMapper;
import com.erp.inventory.infrastructure.persistence.repository.SpringDataPurchaseOrderItemRepository;
import com.erp.inventory.infrastructure.persistence.repository.SpringDataPurchaseOrderRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class PurchaseOrderPersistenceAdapter implements PurchaseOrderRepositoryPort {
    private final SpringDataPurchaseOrderRepository poRepo;
    private final SpringDataPurchaseOrderItemRepository itemRepo;

    public PurchaseOrderPersistenceAdapter(SpringDataPurchaseOrderRepository poRepo,
                                           SpringDataPurchaseOrderItemRepository itemRepo) {
        this.poRepo = poRepo;
        this.itemRepo = itemRepo;
    }

    @Override
    public PurchaseOrder save(PurchaseOrder purchaseOrder) {
        PurchaseOrderJpaEntity savedPo = poRepo.save(PurchaseOrderPersistenceMapper.toEntity(purchaseOrder));
        List<PurchaseOrderItemJpaEntity> savedItems = itemRepo.saveAll(
                PurchaseOrderPersistenceMapper.toItemEntities(purchaseOrder)
        );
        return PurchaseOrderPersistenceMapper.toDomain(savedPo, savedItems);
    }

    @Override
    public Optional<PurchaseOrder> findById(PurchaseOrderId id, TenantId tenantId) {
        return poRepo.findByIdAndTenantId(id.getValue(), tenantId.getValue())
                .map(po -> PurchaseOrderPersistenceMapper.toDomain(
                        po, itemRepo.findByPurchaseOrderIdAndTenantId(po.getId(), tenantId.getValue())));
    }

    @Override
    public List<PurchaseOrder> findByFilters(TenantId tenantId, BranchId branchId, SupplierId supplierId, PurchaseOrderStatus status) {
        return poRepo.findAllByTenantIdOrderByCreatedAtDesc(tenantId.getValue()).stream()
                .filter(po -> branchId == null || branchId.getValue().equals(po.getBranchId()))
                .filter(po -> supplierId == null || supplierId.getValue().equals(po.getSupplierId()))
                .filter(po -> status == null || status.name().equals(po.getStatus()))
                .map(po -> PurchaseOrderPersistenceMapper.toDomain(
                        po, itemRepo.findByPurchaseOrderIdAndTenantId(po.getId(), tenantId.getValue())))
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByOrderNumberAndTenantId(String orderNumber, TenantId tenantId) {
        return poRepo.existsByOrderNumberAndTenantId(orderNumber, tenantId.getValue());
    }
}
