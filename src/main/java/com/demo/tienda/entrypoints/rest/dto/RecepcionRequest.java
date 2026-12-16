package com.demo.tienda.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Recepción de mercancía en una tienda")
public record RecepcionRequest(
        @Schema(description = "Identificador del producto", example = "1") @NotNull Long productoId,
        @Schema(description = "Identificador de la tienda", example = "1") @NotNull Long tiendaId,
        @Schema(description = "Cantidad recibida", example = "50") @Positive int cantidad) {
}
