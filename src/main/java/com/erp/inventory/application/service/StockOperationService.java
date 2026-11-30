package com.erp.inventory.application.service;

import com.erp.inventory.application.dto.command.RegisterStockMovementCommand;
import com.erp.inventory.application.dto.command.ReleaseStockCommand;
import com.erp.inventory.application.dto.command.ReserveStockCommand;
import com.erp.inventory.application.dto.result.StockBalanceResult;
import com.erp.inventory.application.dto.result.StockMovementResult;
import com.erp.inventory.application.usecase.StockOperationUseCase;
import com.erp.inventory.domain.exception.BranchNotFoundException;
import com.erp.inventory.domain.exception.InsufficientStockException;
import com.erp.inventory.domain.exception.SparePartNotFoundException;
import com.erp.inventory.domain.model.MovementType;
import com.erp.inventory.domain.model.Product;
import com.erp.inventory.domain.model.ProductBatch;
import com.erp.inventory.domain.model.StockLot;
import com.erp.inventory.domain.model.SparePart;
import com.erp.inventory.domain.model.StockMovement;
import com.erp.inventory.domain.port.BranchRepositoryPort;
import com.erp.inventory.domain.port.ProductBatchRepositoryPort;
import com.erp.inventory.domain.port.ProductRepositoryPort;
import com.erp.inventory.domain.port.SparePartRepositoryPort;
import com.erp.inventory.domain.event.StockLowEvent;
import com.erp.inventory.domain.event.StockReleasedEvent;
import com.erp.inventory.domain.event.StockReservedEvent;
import com.erp.inventory.domain.model.StockOutboxMessage;
import com.erp.inventory.domain.port.StockLotRepositoryPort;
import com.erp.inventory.domain.port.StockOutboxRepositoryPort;
import com.erp.inventory.domain.port.StockMovementRepositoryPort;
import com.erp.inventory.domain.port.UnitOfWork;
import com.erp.inventory.domain.valueobject.BranchId;
import com.erp.inventory.domain.valueobject.IdempotencyKey;
import com.erp.inventory.domain.valueobject.ProductId;
import com.erp.inventory.domain.valueobject.Quantity;
import com.erp.inventory.domain.valueobject.SparePartId;
import com.erp.inventory.domain.valueobject.TenantId;
import com.erp.inventory.application.logging.SecurityEventLogger;
import com.erp.inventory.infrastructure.messaging.DomainEventSerializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stock operations: incoming movements, outgoing movements, reservations, commits, and releases.
 *
 * <p>Three core rules govern the service:
 *
 * <ol>
 *   <li><strong>Idempotency is claimed in the database</strong>: registering the movement
 *       constitutes the claim of the key, where uniqueness constraints arbitrate between
 *       concurrent requests with the same key. A separate query-then-insert pattern leaves
 *       a race window where two concurrent requests could both pass and insert duplicates.</li>
 *   <li>Available quantity is computed with <strong>lots locked</strong> in arrival order:
 *       two concurrent reservations cannot over-reserve, as the second waits for the lock
 *       and reads already discounted stock.</li>
 *   <li>Stock balance is valued using <strong>lots</strong> rather than the net sum of movements:
 *       the balance reflects total quantity, and individual lot costs determine total value.</li>
 * </ol>
 */
@Service
public class StockOperationService implements StockOperationUseCase {

    private final StockMovementRepositoryPort movementRepository;
    private final StockLotRepositoryPort lotRepository;
    private final SparePartRepositoryPort sparePartRepository;
    private final BranchRepositoryPort branchRepository;
    private final StockOutboxRepositoryPort outboxRepository;
    private final DomainEventSerializer eventSerializer;
    private final UnitOfWork unitOfWork;
    private final ProductRepositoryPort productRepository;
    private final ProductBatchRepositoryPort productBatchRepository;

    public StockOperationService(StockMovementRepositoryPort movementRepository,
                                  StockLotRepositoryPort lotRepository,
                                  SparePartRepositoryPort sparePartRepository,
                                  BranchRepositoryPort branchRepository,
                                  StockOutboxRepositoryPort outboxRepository,
                                  DomainEventSerializer eventSerializer,
                                  UnitOfWork unitOfWork) {
        this(movementRepository, lotRepository, sparePartRepository, branchRepository,
                outboxRepository, eventSerializer, unitOfWork, null, null);
    }

    @Autowired
    public StockOperationService(StockMovementRepositoryPort movementRepository,
                                  StockLotRepositoryPort lotRepository,
                                  SparePartRepositoryPort sparePartRepository,
                                  BranchRepositoryPort branchRepository,
                                  StockOutboxRepositoryPort outboxRepository,
                                  DomainEventSerializer eventSerializer,
                                  UnitOfWork unitOfWork,
                                  @Autowired(required = false) ProductRepositoryPort productRepository,
                                  @Autowired(required = false) ProductBatchRepositoryPort productBatchRepository) {
        this.movementRepository = movementRepository;
        this.lotRepository = lotRepository;
        this.sparePartRepository = sparePartRepository;
        this.branchRepository = branchRepository;
        this.outboxRepository = outboxRepository;
        this.eventSerializer = eventSerializer;
        this.unitOfWork = unitOfWork;
        this.productRepository = productRepository;
        this.productBatchRepository = productBatchRepository;
    }

    @Override
    public StockMovementResult registerMovement(RegisterStockMovementCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            SparePartId partId = new SparePartId(cmd.sparePartId());
            BranchId branchId = new BranchId(cmd.branchId());
            validateEntitiesExist(partId, branchId, tenantId);
            MovementType type = MovementType.valueOf(cmd.movementType().toUpperCase());
            Quantity qty = Quantity.of(cmd.quantity());

            List<StockLot> lotes = lotRepository.bloquearLotes(tenantId, partId, branchId);

            if (type == MovementType.IN) {
                // An incoming movement OPENS a lot: the actual purchase unit cost
                // values the stock from this point forward.
                BigDecimal coste = cmd.unitCost() != null ? cmd.unitCost() : BigDecimal.ZERO;
                StockLot lote = StockLot.open(tenantId, partId, branchId, qty.getValue(), coste, Instant.now());
                lotRepository.guardar(lote);
                StockMovement movimiento = StockMovement.create(tenantId, partId, branchId, type, qty,
                        cmd.referenceId(), claveDe(cmd.idempotencyKey()), coste);
                return toResult(reclamar(movimiento));
            }

            if (type == MovementType.OUT) {
                int disponible = disponibles(lotes);
                if (disponible < qty.getValue()) {
                    throw new InsufficientStockException("Stock insuficiente para salida. Disponible: "
                            + disponible + ", solicitado: " + qty.getValue());
                }
            }

            StockMovement movimiento = StockMovement.create(tenantId, partId, branchId, type, qty,
                    cmd.referenceId(), claveDe(cmd.idempotencyKey()));
            Optional<StockMovement> yaReclamado = movementRepository.claim(movimiento);
            if (yaReclamado.isPresent()) {
                return toResult(yaReclamado.get());
            }

            if (type == MovementType.OUT) {
                consumir(lotes, qty.getValue());
                guardarLotes(lotes);
                avisarSiStockBajo(tenantId, partId, branchId, lotes);
            }
            return toResult(movimiento);
        });
    }

    @Override
    public StockMovementResult reserve(ReserveStockCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            SparePartId partId = new SparePartId(cmd.sparePartId());
            BranchId branchId = new BranchId(cmd.branchId());
            validateEntitiesExist(partId, branchId, tenantId);

            // Lots are LOCKED: computing availability while locked prevents over-reservation.
            List<StockLot> lotes = lotRepository.bloquearLotes(tenantId, partId, branchId);

            StockMovement movimiento = StockMovement.create(tenantId, partId, branchId, MovementType.RESERVE,
                    Quantity.of(cmd.quantity()), cmd.workOrderId(), claveDe(cmd.idempotencyKey()));

            // Claiming precedes balance checks: if the idempotency key was already claimed,
            // the result of the earlier request is returned without re-checking balance or consuming lots.
            Optional<StockMovement> yaReclamado = movementRepository.claim(movimiento);
            if (yaReclamado.isPresent()) {
                return toResult(yaReclamado.get());
            }

            int disponible = disponibles(lotes);
            if (disponible < cmd.quantity()) {
                // The transaction rolls back: the movement is discarded and the key
                // remains FREE for a retry. A failure is not cached as a final result.
                throw new InsufficientStockException("No hay suficiente stock disponible para reservar. Disponible: "
                        + disponible + ", Requerido: " + cmd.quantity());
            }

            reservar(lotes, cmd.quantity());
            guardarLotes(lotes);

            StockReservedEvent evento = new StockReservedEvent(tenantId.getValue(),
                    movimiento.getId().getValue(), partId.getValue(), branchId.getValue(),
                    cmd.quantity(), cmd.workOrderId());
            guardarEnBandeja(movimiento, evento);
            SecurityEventLogger.registrar("stock_reservado", tenantId.getValue(), null,
                    org.slf4j.MDC.get("trace_id"), "OK",
                    java.util.Map.of("movimiento_id", movimiento.getId().getValue().toString(),
                            "cantidad", String.valueOf(cmd.quantity())));
            avisarSiStockBajo(tenantId, partId, branchId, lotes);

            return toResult(movimiento);
        });
    }

    @Override
    public StockMovementResult release(ReleaseStockCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            SparePartId partId = new SparePartId(cmd.sparePartId());
            BranchId branchId = new BranchId(cmd.branchId());
            validateEntitiesExist(partId, branchId, tenantId);

            List<StockLot> lotes = lotRepository.bloquearLotes(tenantId, partId, branchId);

            StockMovement movimiento = StockMovement.create(tenantId, partId, branchId, MovementType.RELEASE,
                    Quantity.of(cmd.quantity()), cmd.workOrderId(), claveDe(cmd.idempotencyKey()));

            Optional<StockMovement> yaReclamado = movementRepository.claim(movimiento);
            if (yaReclamado.isPresent()) {
                return toResult(yaReclamado.get());
            }

            int reservadas = reservadas(lotes);
            if (reservadas < cmd.quantity()) {
                throw new InsufficientStockException("No hay stock reservado suficiente para liberar. "
                        + "Reservado: " + reservadas + ", Requerido: " + cmd.quantity());
            }

            liberar(lotes, cmd.quantity());
            guardarLotes(lotes);

            StockReleasedEvent evento = new StockReleasedEvent(tenantId.getValue(),
                    movimiento.getId().getValue(), partId.getValue(), branchId.getValue(),
                    cmd.quantity(), cmd.workOrderId());
            guardarEnBandeja(movimiento, evento);
            SecurityEventLogger.registrar("stock_liberado", tenantId.getValue(), null,
                    org.slf4j.MDC.get("trace_id"), "OK",
                    java.util.Map.of("movimiento_id", movimiento.getId().getValue().toString(),
                            "cantidad", String.valueOf(cmd.quantity())));

            return toResult(movimiento);
        });
    }

    /**
     * Commits a reservation: reserved stock is permanently consumed and the reservation is resolved.
     *
     * <p>Without this operation, reservations approved by a work order would never transition
     * into actual consumptions, leaving stock indefinitely reserved.
     */
    @Override
    public StockMovementResult commit(ReserveStockCommand cmd) {
        return unitOfWork.callInTransaction(() -> {
            TenantId tenantId = new TenantId(cmd.tenantId());
            SparePartId partId = new SparePartId(cmd.sparePartId());
            BranchId branchId = new BranchId(cmd.branchId());
            validateEntitiesExist(partId, branchId, tenantId);

            List<StockLot> lotes = lotRepository.bloquearLotes(tenantId, partId, branchId);

            StockMovement movimiento = StockMovement.create(tenantId, partId, branchId, MovementType.COMMIT,
                    Quantity.of(cmd.quantity()), cmd.workOrderId(), claveDe(cmd.idempotencyKey()));

            Optional<StockMovement> yaReclamado = movementRepository.claim(movimiento);
            if (yaReclamado.isPresent()) {
                return toResult(yaReclamado.get());
            }

            // If the lot does not hold sufficient reserved units, the commit is REJECTED:
            // silently succeeding would keep stock orphaned and record an uncommitted consumption.
            int reservadas = reservadas(lotes);
            if (reservadas < cmd.quantity()) {
                throw new InsufficientStockException("No hay stock reservado suficiente para confirmar. "
                        + "Reservado: " + reservadas + ", Requerido: " + cmd.quantity());
            }

            consumirReservado(lotes, cmd.quantity());
            guardarLotes(lotes);
            consumeProductBatchesIfPresent(tenantId, partId, cmd.quantity());
            avisarSiStockBajo(tenantId, partId, branchId, lotes);
            SecurityEventLogger.registrar("stock_confirmado", tenantId.getValue(), null,
                    org.slf4j.MDC.get("trace_id"), "OK",
                    java.util.Map.of("movimiento_id", movimiento.getId().getValue().toString(),
                            "cantidad", String.valueOf(cmd.quantity())));

            return toResult(movimiento);
        });
    }

    /**
     * Retrieves the spare part stock balance at a branch, including monetary VALUATION.
     *
     * <p>The valuation is derived from remaining lots rather than summed movements:
     * the balance indicates unit quantities, and lots determine their value.
     */
    @Override
    public StockBalanceResult getBalance(UUID sparePartId, UUID branchId, UUID tenantId) {
        return unitOfWork.callInTransaction(() -> saldoDe(sparePartId, branchId, tenantId));
    }

    private StockBalanceResult saldoDe(UUID sparePartId, UUID branchId, UUID tenantId) {
        TenantId tId = new TenantId(tenantId);
        SparePartId pId = new SparePartId(sparePartId);
        BranchId bId = new BranchId(branchId);

        List<StockLot> lotes = lotRepository.listar(tId, pId, bId);

        int entradas = 0;
        int totalReservado = 0;
        int disponible = 0;
        BigDecimal valorDisponible = BigDecimal.ZERO;
        BigDecimal valorReservado = BigDecimal.ZERO;

        for (StockLot lote : lotes) {
            entradas += lote.getQuantity();
            totalReservado += lote.getReservedQuantity();
            disponible += lote.getAvailableQuantity();
            valorDisponible = valorDisponible.add(lote.getAvailableValue());
            valorReservado = valorReservado.add(lote.getReservedValue());
        }

        // Outgoing quantities were already deducted from lots upon consumption.
        int salidas = Math.max(0, entradas - disponible - totalReservado);

        return new StockBalanceResult(sparePartId, branchId, entradas, salidas, totalReservado,
                disponible, valorDisponible, valorReservado);
    }

    /**
     * Persists the event in the OUTBOX within the SAME transaction that commits
     * the stock change: either both commit, or neither does. Publishing directly
     * inside the business transaction is avoided to prevent the event bus from
     * receiving events that the database never committed.
     */
    private void guardarEnBandeja(StockMovement movimiento, com.erp.inventory.domain.event.DomainEvent evento) {
        StockOutboxMessage mensaje = StockOutboxMessage.of(
                movimiento.getId().getValue(),
                movimiento.getTenantId().getValue(),
                evento.getEventId(),
                evento.getEventType(),
                eventSerializer.serialize(evento));
        outboxRepository.save(mensaje);
    }

    /**
     * Emits a low-stock alert when available stock drops below the configured threshold.
     *
     * <p>The notification records the level at the moment of the movement: subsequent
     * threshold adjustments do not alter historical notifications.
     */
    private void avisarSiStockBajo(TenantId tenantId, SparePartId partId, BranchId branchId,
                                   List<StockLot> lotes) {
        int disponible = disponibles(lotes);
        int umbral = sparePartRepository.findById(partId, tenantId)
                .map(SparePart::getMinStock)
                .orElse(0);

        if (disponible >= umbral) {
            return;
        }

        StockLowEvent aviso = new StockLowEvent(tenantId.getValue(), partId.getValue(),
                branchId.getValue(), disponible, umbral);
        StockOutboxMessage mensaje = StockOutboxMessage.of(
                partId.getValue(),
                tenantId.getValue(),
                aviso.getEventId(),
                aviso.getEventType(),
                eventSerializer.serialize(aviso));
        outboxRepository.save(mensaje);
    }

    private StockMovement reclamar(StockMovement movimiento) {
        Optional<StockMovement> yaReclamado = movementRepository.claim(movimiento);
        return yaReclamado.orElse(movimiento);
    }

    private IdempotencyKey claveDe(String idempotencyKey) {
        return idempotencyKey != null && !idempotencyKey.isBlank()
                ? IdempotencyKey.of(idempotencyKey)
                : null;
    }

    private int disponibles(List<StockLot> lotes) {
        return lotes.stream().mapToInt(StockLot::getAvailableQuantity).sum();
    }

    /** Sums reserved units across lots. */
    private int reservadas(List<StockLot> lotes) {
        return lotes.stream().mapToInt(StockLot::getReservedQuantity).sum();
    }

    /** Consumes oldest lots first: FIFO. */
    private void consumir(List<StockLot> lotes, int unidades) {
        int restantes = unidades;
        for (StockLot lote : lotes) {
            if (restantes <= 0) {
                break;
            }
            int delLote = Math.min(restantes, lote.getAvailableQuantity());
            if (delLote <= 0) {
                continue;
            }
            lote.consume(delLote);
            restantes = restantes - delLote;
        }
    }

    /** Consumes ALREADY RESERVED units from oldest lots first. */
    private void consumirReservado(List<StockLot> lotes, int unidades) {
        int restantes = unidades;
        for (StockLot lote : lotes) {
            if (restantes <= 0) {
                break;
            }
            int delLote = Math.min(restantes, lote.getReservedQuantity());
            if (delLote <= 0) {
                continue;
            }
            lote.consumeReserved(delLote);
            restantes = restantes - delLote;
        }
    }

    /** Reserves units from oldest lots first. */
    private void reservar(List<StockLot> lotes, int unidades) {
        int restantes = unidades;
        for (StockLot lote : lotes) {
            if (restantes <= 0) {
                break;
            }
            int delLote = Math.min(restantes, lote.getAvailableQuantity());
            if (delLote <= 0) {
                continue;
            }
            lote.reserve(delLote);
            restantes = restantes - delLote;
        }
    }

    /** Releases reserved units back to oldest lots first. */
    private void liberar(List<StockLot> lotes, int unidades) {
        int restantes = unidades;
        for (StockLot lote : lotes) {
            if (restantes <= 0) {
                break;
            }
            int delLote = Math.min(restantes, lote.getReservedQuantity());
            if (delLote <= 0) {
                continue;
            }
            lote.release(delLote);
            restantes = restantes - delLote;
        }
    }

    private void guardarLotes(List<StockLot> lotes) {
        lotes.forEach(lotRepository::guardar);
    }

    private void validateEntitiesExist(SparePartId partId, BranchId branchId, TenantId tenantId) {
        if (!branchRepository.existsById(branchId, tenantId)) {
            throw new BranchNotFoundException(branchId.getValue().toString());
        }
        if (!sparePartRepository.existsById(partId, tenantId)) {
            Product product = productRepository != null
                    ? productRepository.findById(ProductId.of(partId.getValue()), tenantId).orElse(null)
                    : null;
            if (product == null) {
                throw new SparePartNotFoundException(partId.getValue().toString());
            }
            sparePartRepository.save(new SparePart(
                    partId,
                    tenantId,
                    product.getSku(),
                    product.getName(),
                    product.getMinimumStock(),
                    product.getCreatedAt()
            ));
            syncProductBatchesToStockLots(tenantId, partId, product.getBranchId());
        } else {
            List<StockLot> existingLots = lotRepository.bloquearLotes(tenantId, partId, branchId);
            if (existingLots.isEmpty() && productRepository != null) {
                productRepository.findById(ProductId.of(partId.getValue()), tenantId)
                        .filter(p -> p.getBranchId().equals(branchId))
                        .ifPresent(p -> syncProductBatchesToStockLots(tenantId, partId, p.getBranchId()));
            }
        }
    }

    private void syncProductBatchesToStockLots(TenantId tenantId, SparePartId partId, BranchId productBranchId) {
        if (productBatchRepository == null) {
            return;
        }
        List<ProductBatch> batches = productBatchRepository
                .findByProductId(ProductId.of(partId.getValue()), tenantId)
                .stream()
                .filter(b -> b.getRemainingQuantity() > 0)
                .sorted(Comparator.comparing(ProductBatch::getCreatedAt))
                .toList();
        for (ProductBatch batch : batches) {
            BigDecimal cost = batch.getPurchasePrice() != null ? batch.getPurchasePrice().getAmount() : BigDecimal.ZERO;
            lotRepository.guardar(StockLot.open(
                    tenantId,
                    partId,
                    productBranchId,
                    batch.getRemainingQuantity(),
                    cost,
                    batch.getCreatedAt()
            ));
        }
    }

    private void consumeProductBatchesIfPresent(TenantId tenantId, SparePartId partId, int quantity) {
        if (productBatchRepository == null || quantity <= 0) {
            return;
        }
        List<ProductBatch> batches = productBatchRepository
                .findByProductId(ProductId.of(partId.getValue()), tenantId)
                .stream()
                .filter(b -> b.getRemainingQuantity() > 0)
                .sorted(Comparator.comparing(ProductBatch::getCreatedAt))
                .toList();
        if (batches.isEmpty()) {
            return;
        }
        int remaining = quantity;
        for (ProductBatch batch : batches) {
            if (remaining <= 0) {
                break;
            }
            int take = Math.min(remaining, batch.getRemainingQuantity());
            batch.consume(take);
            productBatchRepository.save(batch);
            remaining -= take;
        }
    }

    private StockMovementResult toResult(StockMovement m) {
        return new StockMovementResult(
                m.getId().getValue(), m.getTenantId().getValue(),
                m.getSparePartId().getValue(), m.getBranchId().getValue(),
                m.getMovementType().name(), m.getQuantity().getValue(),
                m.getReferenceId(), m.getIdempotencyKey() == null ? null : m.getIdempotencyKey().getValue(),
                m.getCreatedAt()
        );
    }
}
