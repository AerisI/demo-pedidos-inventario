package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.model.Disponibilidad;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Existencias de un producto en una tienda")
public record DisponibilidadResponse(Long productoId, Long tiendaId, int cantidad) {

    public static DisponibilidadResponse desde(Disponibilidad d) {
        return new DisponibilidadResponse(d.productoId(), d.tiendaId(), d.cantidad());
    }
}
