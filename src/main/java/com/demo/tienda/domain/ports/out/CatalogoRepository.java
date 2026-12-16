package com.demo.tienda.domain.ports.out;

import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import java.util.List;
import java.util.Optional;

/**
 * Consulta del catálogo de productos y tiendas.
 */
public interface CatalogoRepository {

    Optional<Producto> buscarProducto(Long id);

    List<Producto> listarProductosActivos();

    List<Tienda> listarTiendas();

    Optional<Tienda> buscarTienda(Long id);
}
