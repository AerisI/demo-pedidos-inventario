package com.demo.tienda.domain.ports.in;

import com.demo.tienda.domain.model.OrdenReposicion;

/**
 * Caso de uso de reabastecimiento de mercancía.
 */
public interface ReabastecerUseCase {

    /**
     * Solicita al proveedor la reposición de un producto para una tienda.
     *
     * @throws IllegalArgumentException si la cantidad no es positiva
     * @throws com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException si el producto o la tienda no existen
     */
    OrdenReposicion solicitar(Long productoId, Long tiendaId, int cantidad);

    /**
     * Registra la recepción de mercancía en el inventario de la tienda.
     *
     * @throws IllegalArgumentException si la cantidad no es positiva
     * @throws com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException si el producto o la tienda no existen
     */
    void registrarRecepcion(Long productoId, Long tiendaId, int cantidad);
}
