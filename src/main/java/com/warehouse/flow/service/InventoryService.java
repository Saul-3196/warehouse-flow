package com.warehouse.flow.service;

import com.warehouse.flow.dto.InventoryItemRequest;
import com.warehouse.flow.dto.InventoryItemResponse;
import com.warehouse.flow.dto.StockMovementRequest;
import com.warehouse.flow.dto.StockMovementResponse;
import com.warehouse.flow.entity.InventoryItem;
import com.warehouse.flow.entity.StockMovement;
import com.warehouse.flow.model.enums.ItemCategory;
import com.warehouse.flow.model.enums.ItemSubcategory;
import com.warehouse.flow.model.enums.MovementType;
import com.warehouse.flow.model.enums.StockStatus;
import com.warehouse.flow.repository.InventoryItemRepository;
import com.warehouse.flow.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryItemRepository repository;
    private final StockMovementRepository movementRepository;

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getAllItems() {
        return repository.findAllOrderedByFefo().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse getItemById(Long id) {
        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la línea de inventario con ID: " + id));
        return mapToResponse(item);
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getItemsBySku(String sku) {
        return repository.findBySkuOrderByExpirationDateAscBatchNumberAsc(sku.toUpperCase().trim()).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> searchItems(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllItems();
        }
        return repository.searchOrderedByFefo(query.trim()).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getItemsByCategory(ItemCategory category) {
        return repository.findByCategoryOrderByExpirationDateAscBatchNumberAsc(category).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getItemsBySubcategory(ItemSubcategory subcategory) {
        return repository.findBySubcategoryOrderByExpirationDateAscBatchNumberAsc(subcategory).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public InventoryItemResponse createItem(InventoryItemRequest request) {
        String normalizedSku = request.getSku().toUpperCase().trim();
        String normalizedBatch = request.getBatchNumber() != null && !request.getBatchNumber().isBlank()
                ? request.getBatchNumber().toUpperCase().trim()
                : "SIN-LOTE";
        String normalizedLocation = request.getLocation() != null && !request.getLocation().isBlank()
                ? request.getLocation().toUpperCase().trim()
                : "SIN-UBICAR";

        if (repository.existsBySkuAndBatchNumberAndLocation(normalizedSku, normalizedBatch, normalizedLocation)) {
            throw new IllegalArgumentException(
                    String.format("Ya existe el artículo %s con lote %s en la ubicación %s. Registra una entrada sobre esa línea.",
                            normalizedSku, normalizedBatch, normalizedLocation)
            );
        }

        StockStatus initialStatus = request.getQuantity().compareTo(BigDecimal.ZERO) > 0
                ? StockStatus.AVAILABLE
                : StockStatus.DEPLETED;

        InventoryItem item = InventoryItem.builder()
                .sku(normalizedSku)
                .name(request.getName().trim())
                .category(request.getCategory())
                .subcategory(request.getSubcategory())
                .quantity(request.getQuantity())
                .unitOfMeasure(request.getUnitOfMeasure())
                .batchNumber(normalizedBatch)
                .expirationDate(request.getExpirationDate())
                .location(normalizedLocation)
                .status(initialStatus)
                .build();

        InventoryItem saved = repository.save(item);

        if (saved.getQuantity().compareTo(BigDecimal.ZERO) > 0) {
            StockMovement initialMovement = StockMovement.builder()
                    .item(saved)
                    .type(MovementType.INBOUND)
                    .quantity(saved.getQuantity())
                    .previousStock(BigDecimal.ZERO)
                    .newStock(saved.getQuantity())
                    .reason("Alta inicial de palet/lote " + normalizedBatch)
                    .build();
            movementRepository.save(initialMovement);
        }

        return mapToResponse(saved);
    }

    @Transactional
    public InventoryItemResponse updateStock(Long id, BigDecimal newQuantity) {
        if (newQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }

        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la línea de inventario con ID: " + id));

        BigDecimal previousStock = item.getQuantity();
        item.setQuantity(newQuantity);
        updateItemStatus(item, newQuantity);

        InventoryItem updated = repository.save(item);

        StockMovement movement = StockMovement.builder()
                .item(updated)
                .type(MovementType.ADJUSTMENT)
                .quantity(newQuantity.subtract(previousStock).abs())
                .previousStock(previousStock)
                .newStock(newQuantity)
                .reason("Ajuste directo de stock")
                .build();
        movementRepository.save(movement);

        return mapToResponse(updated);
    }

    @Transactional
    public StockMovementResponse registerMovement(Long itemId, StockMovementRequest request) {
        InventoryItem item = repository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la línea de inventario con ID: " + itemId));

        BigDecimal previousStock = item.getQuantity();
        BigDecimal movementQty = request.getQuantity();
        BigDecimal newStock;

        switch (request.getType()) {
            case INBOUND -> newStock = previousStock.add(movementQty);
            case OUTBOUND, WASTE -> {
                if (previousStock.compareTo(movementQty) < 0) {
                    throw new IllegalArgumentException(
                            String.format("Stock insuficiente en lote %s (%s). Disponible: %s %s, solicitado: %s",
                                    item.getBatchNumber(), item.getSku(), previousStock, item.getUnitOfMeasure(), movementQty)
                    );
                }
                newStock = previousStock.subtract(movementQty);
            }
            case ADJUSTMENT -> newStock = movementQty;
            default -> throw new IllegalArgumentException("Tipo de movimiento no soportado");
        }

        item.setQuantity(newStock);
        updateItemStatus(item, newStock);
        repository.save(item);

        StockMovement movement = StockMovement.builder()
                .item(item)
                .type(request.getType())
                .quantity(movementQty)
                .previousStock(previousStock)
                .newStock(newStock)
                .reason(request.getReason() != null && !request.getReason().isBlank()
                        ? request.getReason().trim()
                        : defaultReason(request.getType()))
                .build();

        return mapToMovementResponse(movementRepository.save(movement));
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovementsByItemId(Long itemId) {
        if (!repository.existsById(itemId)) {
            throw new IllegalArgumentException("No se encontró la línea de inventario con ID: " + itemId);
        }
        return movementRepository.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .map(this::mapToMovementResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovementsBySku(String sku) {
        return movementRepository.findByItemSkuOrderByCreatedAtDesc(sku.toUpperCase().trim()).stream()
                .map(this::mapToMovementResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getRecentMovements() {
        return movementRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(this::mapToMovementResponse)
                .collect(Collectors.toList());
    }

    private void updateItemStatus(InventoryItem item, BigDecimal stock) {
        if (stock.compareTo(BigDecimal.ZERO) == 0) {
            item.setStatus(StockStatus.DEPLETED);
        } else if (item.getStatus() == StockStatus.DEPLETED) {
            item.setStatus(StockStatus.AVAILABLE);
        }
    }

    private String defaultReason(MovementType type) {
        return switch (type) {
            case INBOUND -> "Entrada de mercancía";
            case OUTBOUND -> "Salida de almacén";
            case ADJUSTMENT -> "Regularización de inventario";
            case WASTE -> "Merma / Rotura";
        };
    }

    private InventoryItemResponse mapToResponse(InventoryItem item) {
        return InventoryItemResponse.builder()
                .id(item.getId())
                .sku(item.getSku())
                .name(item.getName())
                .category(item.getCategory())
                .subcategory(item.getSubcategory())
                .quantity(item.getQuantity())
                .unitOfMeasure(item.getUnitOfMeasure())
                .batchNumber(item.getBatchNumber())
                .expirationDate(item.getExpirationDate())
                .location(item.getLocation())
                .status(item.getStatus())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    private StockMovementResponse mapToMovementResponse(StockMovement movement) {
        return StockMovementResponse.builder()
                .id(movement.getId())
                .sku(movement.getItem().getSku())
                .itemName(movement.getItem().getName())
                .batchNumber(movement.getItem().getBatchNumber())
                .type(movement.getType())
                .quantity(movement.getQuantity())
                .unitOfMeasure(movement.getItem().getUnitOfMeasure())
                .previousStock(movement.getPreviousStock())
                .newStock(movement.getNewStock())
                .reason(movement.getReason())
                .createdAt(movement.getCreatedAt())
                .build();
    }
}