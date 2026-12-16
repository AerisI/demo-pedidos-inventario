package com.demo.tienda.adapters.plsql;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.ports.out.InventarioPort;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador del puerto {@link InventarioPort} sobre el paquete PL/SQL PKG_INVENTARIO y
 * consultas directas a STOCK y ALERTA_STOCK.
 */
@Repository
@Profile("!demo")
public class InventarioPlsqlAdapter implements InventarioPort {

    private static final String PAQUETE = "PKG_INVENTARIO";

    private final JdbcTemplate jdbc;
    private final TraductorErroresOracle traductor;
    private final SimpleJdbcCall disponibilidadFuncion;
    private final SimpleJdbcCall reponerStock;

    public InventarioPlsqlAdapter(JdbcTemplate jdbc, TraductorErroresOracle traductor) {
        this.jdbc = jdbc;
        this.traductor = traductor;
        this.disponibilidadFuncion = new SimpleJdbcCall(jdbc)
                .withCatalogName(PAQUETE).withFunctionName("disponibilidad");
        this.reponerStock = new SimpleJdbcCall(jdbc)
                .withCatalogName(PAQUETE).withProcedureName("reponer_stock");
    }

    @Override
    @Transactional(readOnly = true)
    public Disponibilidad disponibilidad(Long productoId, Long tiendaId) {
        try {
            BigDecimal cantidad = disponibilidadFuncion.executeFunction(BigDecimal.class,
                    new MapSqlParameterSource("p_producto_id", productoId)
                            .addValue("p_tienda_id", tiendaId));
            return new Disponibilidad(productoId, tiendaId, cantidad == null ? 0 : cantidad.intValue());
        } catch (DataAccessException e) {
            throw traductor.traducirInventario(e, productoId, tiendaId, 0);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Disponibilidad> inventarioDeTienda(Long tiendaId) {
        try {
            return jdbc.query(
                    "SELECT PRODUCTO_ID, TIENDA_ID, CANTIDAD FROM STOCK WHERE TIENDA_ID = ? ORDER BY PRODUCTO_ID",
                    (rs, fila) -> new Disponibilidad(
                            rs.getLong("PRODUCTO_ID"), rs.getLong("TIENDA_ID"), rs.getInt("CANTIDAD")),
                    tiendaId);
        } catch (DataAccessException e) {
            throw traductor.traducirGenerico(e);
        }
    }

    @Override
    @Transactional
    public void reponer(Long productoId, Long tiendaId, int cantidad) {
        try {
            reponerStock.execute(new MapSqlParameterSource("p_producto_id", productoId)
                    .addValue("p_tienda_id", tiendaId)
                    .addValue("p_cantidad", cantidad));
        } catch (DataAccessException e) {
            throw traductor.traducirInventario(e, productoId, tiendaId, cantidad);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlertaStock> alertasAbiertas() {
        try {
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
        } catch (DataAccessException e) {
            throw traductor.traducirGenerico(e);
        }
    }
}
