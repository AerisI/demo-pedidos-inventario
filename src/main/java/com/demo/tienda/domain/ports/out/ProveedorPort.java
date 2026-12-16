package com.demo.tienda.domain.ports.out;

import com.demo.tienda.domain.model.OrdenReposicion;

/**
 * Comunicación con el proveedor externo de mercancía.
 */
public interface ProveedorPort {

    OrdenReposicion solicitarReposicion(String sku, int cantidad);
}
