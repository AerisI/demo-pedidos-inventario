package com.demo.tienda.domain.ports.out;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import java.util.List;

/**
 * Consulta y reposición de existencias por tienda.
 */
public interface InventarioPort {

    Disponibilidad disponibilidad(Long productoId, Long tiendaId);

    List<Disponibilidad> inventarioDeTienda(Long tiendaId);

    void reponer(Long productoId, Long tiendaId, int cantidad);

    List<AlertaStock> alertasAbiertas();
}
