package com.demo.tienda.domain.ports.out;

import java.math.BigDecimal;

/**
 * Procesamiento transaccional de pedidos delegado a la base de datos (PL/SQL).
 */
public interface ProcesamientoPedidoPort {

    /**
     * Confirma el pedido descontando stock y calculando el total (con impuestos).
     *
     * @return total oficial del pedido
     * @throws com.demo.tienda.domain.model.excepcion.StockInsuficienteException si faltan existencias
     * @throws com.demo.tienda.domain.model.excepcion.TransicionInvalidaException si el estado no lo permite
     */
    BigDecimal confirmar(Long pedidoId);

    /**
     * Cancela el pedido, devolviendo el stock si ya estaba confirmado.
     *
     * @throws com.demo.tienda.domain.model.excepcion.TransicionInvalidaException si el estado no lo permite
     */
    void cancelar(Long pedidoId);
}
