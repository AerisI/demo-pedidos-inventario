package com.demo.tienda.domain.service;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.InventarioPort;
import com.demo.tienda.domain.ports.out.ProveedorPort;
import java.util.Objects;

/**
 * Implementación del reabastecimiento: solicita mercancía al proveedor y registra su recepción.
 */
public class ReabastecimientoService implements ReabastecerUseCase {

    private final CatalogoRepository catalogo;
    private final ProveedorPort proveedor;
    private final InventarioPort inventario;

    public ReabastecimientoService(CatalogoRepository catalogo, ProveedorPort proveedor, InventarioPort inventario) {
        this.catalogo = Objects.requireNonNull(catalogo, "catalogo");
        this.proveedor = Objects.requireNonNull(proveedor, "proveedor");
        this.inventario = Objects.requireNonNull(inventario, "inventario");
    }

    @Override
    public OrdenReposicion solicitar(Long productoId, Long tiendaId, int cantidad) {
        exigirCantidadPositiva(cantidad);
        exigirTienda(tiendaId);
        Producto producto = obtenerProducto(productoId);
        return proveedor.solicitarReposicion(producto.sku(), cantidad);
    }

    @Override
    public void registrarRecepcion(Long productoId, Long tiendaId, int cantidad) {
        exigirCantidadPositiva(cantidad);
        exigirTienda(tiendaId);
        obtenerProducto(productoId);
        inventario.reponer(productoId, tiendaId, cantidad);
    }

    private static void exigirCantidadPositiva(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero: " + cantidad);
        }
    }

    private Producto obtenerProducto(Long productoId) {
        if (productoId == null) {
            throw new RecursoNoEncontradoException("Producto", null);
        }
        return catalogo.buscarProducto(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", productoId));
    }

    private void exigirTienda(Long tiendaId) {
        if (tiendaId == null || catalogo.buscarTienda(tiendaId).isEmpty()) {
            throw new RecursoNoEncontradoException("Tienda", tiendaId);
        }
    }
}
