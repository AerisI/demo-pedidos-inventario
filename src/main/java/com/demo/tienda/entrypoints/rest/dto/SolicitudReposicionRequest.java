package com.demo.tienda.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Solicitud de reposición al proveedor")
public record SolicitudReposicionRequest(
        @Schema(description = "Identificador del producto", example = "1") @NotNull Long productoId,
        @Schema(description = "Identificador de la tienda", example = "1") @NotNull Long tiendaId,
        @Schema(description = "Cantidad a reponer", example = "50") @Positive int cantidad) {
}
