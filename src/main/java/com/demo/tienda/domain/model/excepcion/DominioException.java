package com.demo.tienda.domain.model.excepcion;

/**
 * Base común de todas las excepciones de negocio del dominio.
 */
public abstract class DominioException extends RuntimeException {

    protected DominioException(String mensaje) {
        super(mensaje);
    }
}
