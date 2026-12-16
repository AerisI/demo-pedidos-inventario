package com.demo.tienda.domain.service;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.InventarioPort;
import java.util.List;
import java.util.Objects;

/**
 * Implementación de las consultas de inventario. Valida que producto y tienda existan.
 */
public class ConsultaInventarioService implements ConsultarInventarioUseCase {

    private final InventarioPort inventario;
    private final CatalogoRepository catalogo;

    public ConsultaInventarioService(InventarioPort inventario, CatalogoRepository catalogo) {
        this.inventario = Objects.requireNonNull(inventario, "inventario");
        this.catalogo = Objects.requireNonNull(catalogo, "catalogo");
    }

    @Override
    public Disponibilidad disponibilidad(Long productoId, Long tiendaId) {
        exigirProducto(productoId);
        exigirTienda(tiendaId);
        return inventario.disponibilidad(productoId, tiendaId);
    }

    @Override
    public List<Disponibilidad> inventarioDeTienda(Long tiendaId) {
        exigirTienda(tiendaId);
        return inventario.inventarioDeTienda(tiendaId);
    }

    @Override
    public List<AlertaStock> alertasAbiertas() {
        return inventario.alertasAbiertas();
    }

    private void exigirProducto(Long productoId) {
        if (productoId == null || catalogo.buscarProducto(productoId).isEmpty()) {
            throw new RecursoNoEncontradoException("Producto", productoId);
        }
    }

    private void exigirTienda(Long tiendaId) {
        if (tiendaId == null || catalogo.buscarTienda(tiendaId).isEmpty()) {
            throw new RecursoNoEncontradoException("Tienda", tiendaId);
        }
    }
}
