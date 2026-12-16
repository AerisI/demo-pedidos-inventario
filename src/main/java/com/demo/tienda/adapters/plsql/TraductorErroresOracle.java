package com.demo.tienda.adapters.plsql;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * Traduce los errores de Oracle/Spring JDBC a excepciones del dominio.
 *
 * <ul>
 *   <li>ORA-20001 (stock) pasa a {@link StockInsuficienteException}.</li>
 *   <li>ORA-20002 (estado del pedido) pasa a {@link TransicionInvalidaException}.</li>
 *   <li>Cualquier otro error pasa a {@link IllegalStateException} con la causa original.</li>
 * </ul>
 *
 * Los constructores de las excepciones de dominio exigen datos estructurados; los que no
 * se conocen por contexto se extraen del mensaje que genera el PL/SQL.
 */
@Component
public class TraductorErroresOracle {

    static final int ERROR_STOCK_INSUFICIENTE = 20001;
    static final int ERROR_TRANSICION_INVALIDA = 20002;

    private static final Pattern CODIGO_ORA = Pattern.compile("ORA-(\\d{5})");
    private static final Pattern PRODUCTO = Pattern.compile("producto (\\d+)");
    private static final Pattern TIENDA = Pattern.compile("tienda (\\d+)");
    private static final Pattern DISPONIBLE = Pattern.compile("disponible (\\d+)");
    private static final Pattern SOLICITADO = Pattern.compile("solicitado (\\d+)");
    private static final Pattern ESTADO = Pattern.compile("estado (CREADO|CONFIRMADO|CANCELADO)");

    /**
     * Traduce un error ocurrido al operar sobre el stock de un producto en una tienda.
     *
     * @param cantidadSolicitada unidades pedidas por la operación (se usa si el mensaje no las trae)
     */
    public RuntimeException traducirInventario(DataAccessException error, Long productoId,
                                               Long tiendaId, int cantidadSolicitada) {
        String mensaje = mensajeDe(error);
        if (codigoOra(error, mensaje) == ERROR_STOCK_INSUFICIENTE) {
            return stockInsuficiente(mensaje, productoId, tiendaId, cantidadSolicitada);
        }
        return errorGenerico(error);
    }

    /**
     * Traduce un error ocurrido al procesar un pedido.
     *
     * @param destino estado al que se intentaba llegar (CONFIRMADO o CANCELADO)
     */
    public RuntimeException traducirPedido(DataAccessException error, EstadoPedido destino) {
        String mensaje = mensajeDe(error);
        int codigo = codigoOra(error, mensaje);
        if (codigo == ERROR_STOCK_INSUFICIENTE) {
            // Al confirmar, el stock se reserva dentro del PL/SQL: los datos vienen en el mensaje.
            return stockInsuficiente(mensaje, null, null, 0);
        }
        if (codigo == ERROR_TRANSICION_INVALIDA) {
            return new TransicionInvalidaException(estadoOrigen(mensaje), destino);
        }
        return errorGenerico(error);
    }

    /**
     * Cualquier otro fallo de base de datos (conexión, sintaxis, integridad...). Nunca se
     * deja pasar un {@link DataAccessException} ni un {@link SQLException} al dominio.
     */
    public RuntimeException traducirGenerico(DataAccessException error) {
        return errorGenerico(error);
    }

    private StockInsuficienteException stockInsuficiente(String mensaje, Long productoId,
                                                         Long tiendaId, int solicitadaPorDefecto) {
        // Valores no extraíbles del mensaje: producto/tienda se toman del contexto o 0; disponible, 0.
        long producto = numero(PRODUCTO, mensaje, productoId == null ? 0 : productoId);
        long tienda = numero(TIENDA, mensaje, tiendaId == null ? 0 : tiendaId);
        int solicitada = (int) numero(SOLICITADO, mensaje, solicitadaPorDefecto);
        int disponible = (int) numero(DISPONIBLE, mensaje, 0);
        return new StockInsuficienteException(producto, tienda, solicitada, disponible);
    }

    private EstadoPedido estadoOrigen(String mensaje) {
        Matcher m = ESTADO.matcher(mensaje);
        if (m.find()) {
            return EstadoPedido.valueOf(m.group(1));
        }
        if (mensaje.contains("ya está cancelado")) {
            return EstadoPedido.CANCELADO;
        }
        // Por defecto (p. ej. "el pedido no existe"): CREADO, el estado inicial del ciclo de vida.
        return EstadoPedido.CREADO;
    }

    private IllegalStateException errorGenerico(DataAccessException error) {
        return new IllegalStateException("Fallo inesperado en la base de datos: " + mensajeDe(error), error);
    }

    private long numero(Pattern patron, String mensaje, long porDefecto) {
        Matcher m = patron.matcher(mensaje);
        return m.find() ? Long.parseLong(m.group(1)) : porDefecto;
    }

    /** Código ORA-xxxxx de la causa SQL; si no hay, se intenta leer del texto del mensaje. */
    private int codigoOra(Throwable error, String mensaje) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getErrorCode() != 0) {
                return sql.getErrorCode();
            }
        }
        Matcher m = CODIGO_ORA.matcher(mensaje);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** Mensaje más específico disponible: el de la causa raíz SQL o, en su defecto, el propio. */
    private String mensajeDe(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getMessage() != null) {
                return sql.getMessage();
            }
        }
        return error.getMessage() == null ? "" : error.getMessage();
    }
}
