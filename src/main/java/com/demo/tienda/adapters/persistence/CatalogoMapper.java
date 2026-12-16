package com.demo.tienda.adapters.persistence;

import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;

/** Traduce las entidades del catálogo a modelos de dominio. */
final class CatalogoMapper {

    private CatalogoMapper() {
    }

    static Producto aDominio(ProductoEntity e) {
        return new Producto(e.getId(), e.getSku(), e.getNombre(), e.getPrecio(), e.estaActivo());
    }

    static Tienda aDominio(TiendaEntity e) {
        return new Tienda(e.getId(), e.getNombre(), e.getCiudad());
    }
}
