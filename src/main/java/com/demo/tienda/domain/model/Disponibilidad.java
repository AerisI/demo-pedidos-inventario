package com.demo.tienda.domain.model;

/**
 * Existencias de un producto en una tienda.
 */
public record Disponibilidad(Long productoId, Long tiendaId, int cantidad) {
}
