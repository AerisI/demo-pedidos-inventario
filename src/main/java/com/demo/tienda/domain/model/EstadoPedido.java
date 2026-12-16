package com.demo.tienda.domain.model;

import java.util.Set;

/**
 * Estados del ciclo de vida de un pedido y sus transiciones permitidas.
 */
public enum EstadoPedido {
    CREADO,
    CONFIRMADO,
    CANCELADO;

    public boolean puedeTransicionarA(EstadoPedido destino) {
        return destinosPermitidos().contains(destino);
    }

    private Set<EstadoPedido> destinosPermitidos() {
        return switch (this) {
            case CREADO -> Set.of(CONFIRMADO, CANCELADO);
            case CONFIRMADO -> Set.of(CANCELADO);
            case CANCELADO -> Set.of();
        };
    }
}
