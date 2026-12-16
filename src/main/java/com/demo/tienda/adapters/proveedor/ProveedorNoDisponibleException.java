package com.demo.tienda.adapters.proveedor;

/**
 * El proveedor externo no respondió correctamente (error HTTP, red, timeout o respuesta inválida).
 */
public class ProveedorNoDisponibleException extends RuntimeException {

    public ProveedorNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public ProveedorNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
