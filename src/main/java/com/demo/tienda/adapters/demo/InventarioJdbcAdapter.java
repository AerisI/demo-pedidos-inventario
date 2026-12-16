package com.demo.tienda.adapters.demo;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.ports.out.InventarioPort;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador de {@link InventarioPort} para el perfil "demo" (H2, sin PL/SQL).
 * Equivale a {@code InventarioPlsqlAdapter}; el dominio no nota la diferencia.
 */
@Repository
@Profile("demo")
public class InventarioJdbcAdapter implements InventarioPort {

    private final JdbcTemplate jdbc;
    private final StockJdbc stock;

    public InventarioJdbcAdapter(JdbcTemplate jdbc, StockJdbc stock) {
        this.jdbc = jdbc;
        this.stock = stock;
    }

    @Override
    @Transactional(readOnly = true)
    public Disponibilidad disponibilidad(Long productoId, Long tiendaId) {
        return new Disponibilidad(productoId, tiendaId, stock.disponibilidad(productoId, tiendaId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Disponibilidad> inventarioDeTienda(Long tiendaId) {
        return jdbc.query(
                "SELECT PRODUCTO_ID, TIENDA_ID, CANTIDAD FROM STOCK WHERE TIENDA_ID = ? ORDER BY PRODUCTO_ID",
                (rs, fila) -> new Disponibilidad(
                        rs.getLong("PRODUCTO_ID"), rs.getLong("TIENDA_ID"), rs.getInt("CANTIDAD")),
                tiendaId);
    }

    @Override
    @Transactional
    public void reponer(Long productoId, Long tiendaId, int cantidad) {
        stock.reponer(productoId, tiendaId, cantidad);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlertaStock> alertasAbiertas() {
        return jdbc.query(
                "SELECT ID, PRODUCTO_ID, TIENDA_ID, CANTIDAD_ACTUAL, STOCK_MINIMO, CREADA_EN "
                        + "FROM ALERTA_STOCK WHERE ATENDIDA = 'N' ORDER BY CREADA_EN, ID",
                (rs, fila) -> new AlertaStock(
                        rs.getLong("ID"),
                        rs.getLong("PRODUCTO_ID"),
                        rs.getLong("TIENDA_ID"),
                        rs.getInt("CANTIDAD_ACTUAL"),
                        rs.getInt("STOCK_MINIMO"),
                        rs.getTimestamp("CREADA_EN").toInstant(),
                        false));
    }
}
