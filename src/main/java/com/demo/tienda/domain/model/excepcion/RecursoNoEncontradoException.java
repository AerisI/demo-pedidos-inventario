package com.demo.tienda.domain.model.excepcion;

/**
 * Se lanza cuando no existe el recurso solicitado (pedido, producto, tienda...).
 */
public class RecursoNoEncontradoException extends DominioException {

    private final String recurso;
    private final Object id;

    public RecursoNoEncontradoException(String recurso, Object id) {
        super(recurso + " no encontrado: " + id);
        this.recurso = recurso;
        this.id = id;
    }

    public String recurso() {
        return recurso;
    }

    public Object id() {
        return id;
    }
}
