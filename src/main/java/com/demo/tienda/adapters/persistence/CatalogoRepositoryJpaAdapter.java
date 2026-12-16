package com.demo.tienda.adapters.persistence;

import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador: implementa el puerto {@link CatalogoRepository} del dominio sobre Spring Data JPA.
 * Los listados (casi estáticos) se cachean en la caché "catalogo".
 */
@Repository
@Transactional(readOnly = true)
public class CatalogoRepositoryJpaAdapter implements CatalogoRepository {

    public static final String CACHE_CATALOGO = "catalogo";

    private final ProductoJpaRepository productos;
    private final TiendaJpaRepository tiendas;

    public CatalogoRepositoryJpaAdapter(ProductoJpaRepository productos, TiendaJpaRepository tiendas) {
        this.productos = productos;
        this.tiendas = tiendas;
    }

    @Override
    public Optional<Producto> buscarProducto(Long id) {
        return productos.findById(id).map(CatalogoMapper::aDominio);
    }

    @Override
    // Clave explícita: sin parámetros, ambos métodos compartirían la clave por defecto y se pisarían.
    @Cacheable(cacheNames = CACHE_CATALOGO, key = "'productos'")
    public List<Producto> listarProductosActivos() {
        return productos.findByActivoOrderByNombre(ProductoEntity.ACTIVO_SI).stream()
                .map(CatalogoMapper::aDominio)
                .toList();
    }

    @Override
    // Clave explícita: ver listarProductosActivos.
    @Cacheable(cacheNames = CACHE_CATALOGO, key = "'tiendas'")
    public List<Tienda> listarTiendas() {
        return tiendas.findAllByOrderByNombre().stream()
                .map(CatalogoMapper::aDominio)
                .toList();
    }

    @Override
    public Optional<Tienda> buscarTienda(Long id) {
        return tiendas.findById(id).map(CatalogoMapper::aDominio);
    }
}
