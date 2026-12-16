package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.model.AlertaStock;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Alerta de stock bajo")
public record AlertaStockResponse(
        Long id,
        Long productoId,
        Long tiendaId,
        int cantidadActual,
        int stockMinimo,
        Instant creadaEn,
        boolean atendida) {

    public static AlertaStockResponse desde(AlertaStock a) {
        return new AlertaStockResponse(a.id(), a.productoId(), a.tiendaId(),
                a.cantidadActual(), a.stockMinimo(), a.creadaEn(), a.atendida());
    }
}
