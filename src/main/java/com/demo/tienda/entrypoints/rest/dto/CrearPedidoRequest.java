package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Schema(description = "Datos para crear un pedido")
public record CrearPedidoRequest(
        @Schema(description = "Identificador de la tienda", example = "1") @NotNull Long tiendaId,
        @Schema(description = "Líneas del pedido") @NotEmpty @Valid List<LineaRequest> lineas) {

    public CrearPedidoCommand aComando() {
        return new CrearPedidoCommand(tiendaId,
                lineas.stream()
                        .map(l -> new CrearPedidoCommand.LineaSolicitada(l.productoId(), l.cantidad()))
                        .toList());
    }
}
