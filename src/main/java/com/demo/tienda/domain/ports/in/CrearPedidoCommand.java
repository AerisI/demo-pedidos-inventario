package com.demo.tienda.domain.ports.in;

import java.util.List;

/**
 * Datos necesarios para crear un pedido.
 */
public record CrearPedidoCommand(Long tiendaId, List<LineaSolicitada> lineas) {

    /** Producto y cantidad solicitados; el precio se toma del catálogo. */
    public record LineaSolicitada(Long productoId, int cantidad) {
    }
}
