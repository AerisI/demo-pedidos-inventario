package com.demo.tienda.domain.model.excepcion;

import com.demo.tienda.domain.model.EstadoPedido;

/**
 * Se lanza al intentar una transición de estado no permitida en un pedido.
 */
public class TransicionInvalidaException extends DominioException {

    private final EstadoPedido origen;
    private final EstadoPedido destino;

    public TransicionInvalidaException(EstadoPedido origen, EstadoPedido destino) {
        super("Transición de estado no permitida: " + origen + " -> " + destino);
        this.origen = origen;
        this.destino = destino;
    }

    public EstadoPedido origen() {
        return origen;
    }

    public EstadoPedido destino() {
        return destino;
    }
}
