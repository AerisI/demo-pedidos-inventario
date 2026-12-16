package com.demo.tienda.adapters.demo;

import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Operaciones de stock del perfil "demo": réplica en Java y SQL estándar de PKG_INVENTARIO
 * (V4__pkg_inventario.sql) para poder ejecutar la aplicación sobre H2, sin Oracle.
 *
 * <p>Mismas reglas que el PL/SQL: bloqueo de la fila al reservar, error si no alcanza o no
 * existe la fila, alerta única mientras haya una abierta, y cierre de alertas al reponer.
 * No hace commit: la transacción la controla quien llama.
 */
@Component
@Profile("demo")
class StockJdbc {

    private final JdbcTemplate jdbc;

    StockJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    int disponibilidad(long productoId, long tiendaId) {
        List<Integer> filas = jdbc.queryForList(
                "SELECT CANTIDAD FROM STOCK WHERE PRODUCTO_ID = ? AND TIENDA_ID = ?",
                Integer.class, productoId, tiendaId);
        return filas.isEmpty() ? 0 : filas.get(0);
    }

    void reservar(long productoId, long tiendaId, int cantidad) {
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT CANTIDAD, STOCK_MINIMO FROM STOCK WHERE PRODUCTO_ID = ? AND TIENDA_ID = ? FOR UPDATE",
                productoId, tiendaId);
        if (filas.isEmpty()) {
            throw new StockInsuficienteException(productoId, tiendaId, cantidad, 0);
        }
        int actual = ((Number) filas.get(0).get("CANTIDAD")).intValue();
        int minimo = ((Number) filas.get(0).get("STOCK_MINIMO")).intValue();
        if (actual < cantidad) {
            throw new StockInsuficienteException(productoId, tiendaId, cantidad, actual);
        }

        int nueva = actual - cantidad;
        jdbc.update("UPDATE STOCK SET CANTIDAD = ? WHERE PRODUCTO_ID = ? AND TIENDA_ID = ?",
                nueva, productoId, tiendaId);

        if (nueva < minimo) {
            Integer abiertas = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM ALERTA_STOCK WHERE PRODUCTO_ID = ? AND TIENDA_ID = ? AND ATENDIDA = 'N'",
                    Integer.class, productoId, tiendaId);
            if (abiertas == null || abiertas == 0) {
                jdbc.update("INSERT INTO ALERTA_STOCK (PRODUCTO_ID, TIENDA_ID, CANTIDAD_ACTUAL, STOCK_MINIMO) "
                        + "VALUES (?, ?, ?, ?)", productoId, tiendaId, nueva, minimo);
            }
        }
    }

    void liberar(long productoId, long tiendaId, int cantidad) {
        int filas = jdbc.update(
                "UPDATE STOCK SET CANTIDAD = CANTIDAD + ? WHERE PRODUCTO_ID = ? AND TIENDA_ID = ?",
                cantidad, productoId, tiendaId);
        if (filas == 0) {
            throw new StockInsuficienteException(productoId, tiendaId, cantidad, 0);
        }
    }

    void reponer(long productoId, long tiendaId, int cantidad) {
        liberar(productoId, tiendaId, cantidad);
        jdbc.update("UPDATE ALERTA_STOCK SET ATENDIDA = 'S' "
                + "WHERE PRODUCTO_ID = ? AND TIENDA_ID = ? AND ATENDIDA = 'N'", productoId, tiendaId);
    }
}
