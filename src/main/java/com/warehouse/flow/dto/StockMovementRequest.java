package com.warehouse.flow.dto;

import com.warehouse.flow.model.enums.MovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovementRequest {

    @NotNull(message = "El tipo de movimiento es obligatorio (INBOUND, OUTBOUND, ADJUSTMENT, WASTE)")
    private MovementType type;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.001", inclusive = true, message = "La cantidad del movimiento debe ser mayor que cero")
    private BigDecimal quantity;

    @Size(max = 255, message = "El motivo o referencia no puede superar los 255 caracteres")
    private String reason;
}
