package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.model.Pedido;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Pedido de una tienda")
public record PedidoResponse(
        Long id,
        Long tiendaId,
        String estado,
        BigDecimal total,
        Instant creadoEn,
        Instant confirmadoEn,
        List<LineaPedidoResponse> lineas) {

    public static PedidoResponse desde(Pedido pedido) {
        return new PedidoResponse(pedido.id(), pedido.tiendaId(), pedido.estado().name(),
                pedido.total(), pedido.creadoEn(), pedido.confirmadoEn(),
                pedido.lineas().stream().map(LineaPedidoResponse::desde).toList());
    }
}
