package com.demo.tienda.domain.model;

/**
 * Orden de reposición aceptada por el proveedor externo.
 */
public record OrdenReposicion(String numeroOrden, String estado, int diasEntrega) {
}
