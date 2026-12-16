package com.demo.tienda.domain.model.excepcion;

/**
 * Se lanza cuando un pedido incumple sus reglas de construcción
 * (sin líneas, cantidades no positivas, etc.).
 */
public class PedidoInvalidoException extends DominioException {

    public PedidoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
