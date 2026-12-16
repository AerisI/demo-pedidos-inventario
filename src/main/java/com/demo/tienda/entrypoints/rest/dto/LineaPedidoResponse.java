package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.model.LineaPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Línea de un pedido")
public record LineaPedidoResponse(Long productoId, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {

    public static LineaPedidoResponse desde(LineaPedido linea) {
        return new LineaPedidoResponse(linea.productoId(), linea.cantidad(),
                linea.precioUnitario(), linea.subtotal());
    }
}
