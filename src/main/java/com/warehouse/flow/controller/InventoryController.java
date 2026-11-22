package com.warehouse.flow.controller;

import com.warehouse.flow.dto.InventoryItemRequest;
import com.warehouse.flow.dto.InventoryItemResponse;
import com.warehouse.flow.dto.StockMovementRequest;
import com.warehouse.flow.dto.StockMovementResponse;
import com.warehouse.flow.model.enums.ItemCategory;
import com.warehouse.flow.model.enums.ItemSubcategory;
import com.warehouse.flow.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    public ResponseEntity<List<InventoryItemResponse>> getAllItems() {
        return ResponseEntity.ok(inventoryService.getAllItems());
    }

    @GetMapping("/{sku}")
    public ResponseEntity<InventoryItemResponse> getItemBySku(@PathVariable String sku) {
        return ResponseEntity.ok(inventoryService.getItemBySku(sku));
    }

    @GetMapping("/search")
    public ResponseEntity<List<InventoryItemResponse>> searchItems(@RequestParam(required = false) String query) {
        return ResponseEntity.ok(inventoryService.searchItems(query));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<InventoryItemResponse>> getItemsByCategory(@PathVariable ItemCategory category) {
        return ResponseEntity.ok(inventoryService.getItemsByCategory(category));
    }

    @GetMapping("/family/{subcategory}")
    public ResponseEntity<List<InventoryItemResponse>> getItemsBySubcategory(@PathVariable ItemSubcategory subcategory) {
        return ResponseEntity.ok(inventoryService.getItemsBySubcategory(subcategory));
    }

    @PostMapping
    public ResponseEntity<InventoryItemResponse> createItem(@Valid @RequestBody InventoryItemRequest request) {
        InventoryItemResponse created = inventoryService.createItem(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{sku}/stock")
    public ResponseEntity<InventoryItemResponse> updateStock(
            @PathVariable String sku,
            @RequestParam BigDecimal quantity) {
        return ResponseEntity.ok(inventoryService.updateStock(sku, quantity));
    }

    // --- ENDPOINTS DE TRAZABILIDAD / MOVIMIENTOS ---

    @PostMapping("/{sku}/movements")
    public ResponseEntity<StockMovementResponse> registerMovement(
            @PathVariable String sku,
            @Valid @RequestBody StockMovementRequest request) {
        StockMovementResponse movement = inventoryService.registerMovement(sku, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(movement);
    }

    @GetMapping("/{sku}/movements")
    public ResponseEntity<List<StockMovementResponse>> getMovementsBySku(@PathVariable String sku) {
        return ResponseEntity.ok(inventoryService.getMovementsBySku(sku));
    }

    @GetMapping("/movements/recent")
    public ResponseEntity<List<StockMovementResponse>> getRecentMovements() {
        return ResponseEntity.ok(inventoryService.getRecentMovements());
    }
}