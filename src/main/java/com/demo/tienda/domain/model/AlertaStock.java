package com.demo.tienda.domain.model;

import java.time.Instant;

/**
 * Alerta generada cuando las existencias caen por debajo del mínimo.
 */
public record AlertaStock(
        Long id,
        Long productoId,
        Long tiendaId,
        int cantidadActual,
        int stockMinimo,
        Instant creadaEn,
        boolean atendida) {
}
