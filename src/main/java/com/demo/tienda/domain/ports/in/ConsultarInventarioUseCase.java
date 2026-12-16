package com.demo.tienda.domain.ports.in;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import java.util.List;

/**
 * Caso de uso de consulta de inventario por tienda.
 */
public interface ConsultarInventarioUseCase {

    /**
     * Existencias de un producto en una tienda.
     *
     * @throws com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException si el producto o la tienda no existen
     */
    Disponibilidad disponibilidad(Long productoId, Long tiendaId);

    /**
     * Existencias de todos los productos de una tienda.
     *
     * @throws com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException si la tienda no existe
     */
    List<Disponibilidad> inventarioDeTienda(Long tiendaId);

    /**
     * Alertas de stock bajo que siguen abiertas.
     */
    List<AlertaStock> alertasAbiertas();
}
