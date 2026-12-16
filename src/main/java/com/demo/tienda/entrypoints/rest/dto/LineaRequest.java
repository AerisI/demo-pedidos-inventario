package com.demo.tienda.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Línea solicitada de un pedido")
public record LineaRequest(
        @Schema(description = "Identificador del producto", example = "1") @NotNull Long productoId,
        @Schema(description = "Cantidad solicitada", example = "3") @Positive int cantidad) {
}
