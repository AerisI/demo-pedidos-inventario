package com.demo.tienda.domain.model.excepcion;

/**
 * Se lanza cuando no hay existencias suficientes de un producto en una tienda.
 */
public class StockInsuficienteException extends DominioException {

    private final long productoId;
    private final long tiendaId;
    private final int solicitada;
    private final int disponible;

    public StockInsuficienteException(long productoId, long tiendaId, int solicitada, int disponible) {
        super("Stock insuficiente del producto " + productoId + " en la tienda " + tiendaId
                + ": solicitado " + solicitada + ", disponible " + disponible);
        this.productoId = productoId;
        this.tiendaId = tiendaId;
        this.solicitada = solicitada;
        this.disponible = disponible;
    }

    public long productoId() {
        return productoId;
    }

    public long tiendaId() {
        return tiendaId;
    }

    public int solicitada() {
        return solicitada;
    }

    public int disponible() {
        return disponible;
    }
}
