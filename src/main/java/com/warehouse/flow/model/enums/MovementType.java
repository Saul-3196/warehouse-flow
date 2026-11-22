package com.warehouse.flow.model.enums;

public enum MovementType {
    INBOUND,        // Entrada (producción propia o recepción de proveedor)
    OUTBOUND,       // Salida (expedición de pedido o consumo en línea de envasado)
    ADJUSTMENT,     // Regularización de inventario (conteo físico)
    WASTE           // Merma, rotura o caducidad
}
