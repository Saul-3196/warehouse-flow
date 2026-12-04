package com.warehouse.flow.dto;

import com.warehouse.flow.model.enums.MovementType;
import com.warehouse.flow.model.enums.UnitOfMeasure;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovementResponse {
    private Long id;
    private String sku;
    private String itemName;
    private String batchNumber;
    private MovementType type;
    private BigDecimal quantity;
    private UnitOfMeasure unitOfMeasure;
    private BigDecimal previousStock;
    private BigDecimal newStock;
    private String reason;
    private LocalDateTime createdAt;
}