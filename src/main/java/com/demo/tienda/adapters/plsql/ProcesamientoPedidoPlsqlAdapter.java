package com.demo.tienda.adapters.plsql;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.math.BigDecimal;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador del puerto {@link ProcesamientoPedidoPort} sobre el paquete PL/SQL PKG_PEDIDOS.
 * Solo traduce llamadas y errores; las reglas viven en la base de datos.
 */
@Repository
@Profile("!demo")
public class ProcesamientoPedidoPlsqlAdapter implements ProcesamientoPedidoPort {

    private static final String PAQUETE = "PKG_PEDIDOS";

    private final JdbcTemplate jdbc;
    private final TraductorErroresOracle traductor;
    private final SimpleJdbcCall confirmarPedido;
    private final SimpleJdbcCall cancelarPedido;

    public ProcesamientoPedidoPlsqlAdapter(JdbcTemplate jdbc, TraductorErroresOracle traductor) {
        this.jdbc = jdbc;
        this.traductor = traductor;
        this.confirmarPedido = new SimpleJdbcCall(jdbc)
                .withCatalogName(PAQUETE).withProcedureName("confirmar_pedido");
        this.cancelarPedido = new SimpleJdbcCall(jdbc)
                .withCatalogName(PAQUETE).withProcedureName("cancelar_pedido");
    }

    @Override
    @Transactional
    public BigDecimal confirmar(Long pedidoId) {
        try {
            confirmarPedido.execute(new MapSqlParameterSource("p_pedido_id", pedidoId));
            // El total oficial lo calcula y persiste el PL/SQL; se lee tras confirmar.
            return jdbc.queryForObject("SELECT TOTAL FROM PEDIDO WHERE ID = ?", BigDecimal.class, pedidoId);
        } catch (DataAccessException e) {
            throw traductor.traducirPedido(e, EstadoPedido.CONFIRMADO);
        }
    }

    @Override
    @Transactional
    public void cancelar(Long pedidoId) {
        try {
            cancelarPedido.execute(new MapSqlParameterSource("p_pedido_id", pedidoId));
        } catch (DataAccessException e) {
            throw traductor.traducirPedido(e, EstadoPedido.CANCELADO);
        }
    }
}
