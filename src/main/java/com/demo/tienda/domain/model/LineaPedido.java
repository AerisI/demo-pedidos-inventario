package com.demo.tienda.domain.model;

import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import java.math.BigDecimal;

/**
 * Línea de un pedido: producto, cantidad y precio unitario pactado.
 */
public record LineaPedido(Long productoId, int cantidad, BigDecimal precioUnitario) {

    public LineaPedido {
        if (productoId == null) {
            throw new PedidoInvalidoException("La línea debe indicar un producto");
        }
        if (cantidad <= 0) {
            throw new PedidoInvalidoException("La cantidad debe ser mayor que cero: " + cantidad);
        }
        if (precioUnitario != null && precioUnitario.signum() < 0) {
            throw new PedidoInvalidoException("El precio unitario no puede ser negativo");
        }
    }

    /** Importe de la línea (sin impuestos). */
    public BigDecimal subtotal() {
        return precioUnitario == null
                ? BigDecimal.ZERO
                : precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
