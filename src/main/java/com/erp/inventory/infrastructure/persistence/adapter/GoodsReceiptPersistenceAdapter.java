package com.erp.inventory.infrastructure.persistence.adapter;

import com.erp.inventory.domain.model.GoodsReceipt;
import com.erp.inventory.domain.port.GoodsReceiptRepositoryPort;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.GoodsReceiptId;
import com.erp.inventory.domain.valueobject.PurchaseOrderId;
import com.erp.inventory.domain.valueobject.SupplierId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.infrastructure.persistence.mapper.GoodsReceiptPersistenceMapper;
import com.erp.inventory.infrastructure.persistence.repository.SpringDataGoodsReceiptRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class GoodsReceiptPersistenceAdapter implements GoodsReceiptRepositoryPort {
    private final SpringDataGoodsReceiptRepository repo;

    public GoodsReceiptPersistenceAdapter(SpringDataGoodsReceiptRepository repo) {
        this.repo = repo;
    }

    @Override
    public GoodsReceipt save(GoodsReceipt goodsReceipt) {
        return GoodsReceiptPersistenceMapper.toDomain(
                repo.save(GoodsReceiptPersistenceMapper.toEntity(goodsReceipt))
        );
    }

    @Override
    public Optional<GoodsReceipt> findById(GoodsReceiptId id, TenantId tenantId) {
        return repo.findByIdAndTenantId(id.getValue(), tenantId.getValue())
                .map(GoodsReceiptPersistenceMapper::toDomain);
    }

    @Override
    public List<GoodsReceipt> findByFilters(TenantId tenantId,
                                            BranchId branchId,
                                            SupplierId supplierId,
                                            PurchaseOrderId purchaseOrderId,
                                            String invoiceNumber) {
        String normalizedInvoice = (invoiceNumber != null && !invoiceNumber.trim().isEmpty())
                ? invoiceNumber.trim()
                : null;
        return repo.findAllByTenantIdOrderByReceivedAtDesc(tenantId.getValue()).stream()
                .filter(g -> branchId == null || branchId.getValue().equals(g.getBranchId()))
                .filter(g -> supplierId == null || supplierId.getValue().equals(g.getSupplierId()))
                .filter(g -> purchaseOrderId == null || purchaseOrderId.getValue().equals(g.getPurchaseOrderId()))
                .filter(g -> normalizedInvoice == null || normalizedInvoice.equalsIgnoreCase(g.getInvoiceNumber()))
                .map(GoodsReceiptPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByReceiptNumberAndTenantId(String receiptNumber, TenantId tenantId) {
        return repo.existsByReceiptNumberAndTenantId(receiptNumber, tenantId.getValue());
    }
}
