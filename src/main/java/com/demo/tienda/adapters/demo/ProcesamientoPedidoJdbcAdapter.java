package com.demo.tienda.adapters.demo;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador de {@link ProcesamientoPedidoPort} para el perfil "demo" (H2, sin PL/SQL).
 * Réplica de PKG_PEDIDOS (V5__pkg_pedidos.sql): mismas transiciones, mismo orden de reserva
 * de stock por producto y mismo total con IVA del 19 % redondeado a 2 decimales.
 */
@Repository
@Profile("demo")
public class ProcesamientoPedidoJdbcAdapter implements ProcesamientoPedidoPort {

    /** Tasa de IVA aplicada al subtotal del pedido (19 %), igual que c_iva en PKG_PEDIDOS. */
    private static final BigDecimal IVA = new BigDecimal("0.19");

    private final JdbcTemplate jdbc;
    private final StockJdbc stock;

    public ProcesamientoPedidoJdbcAdapter(JdbcTemplate jdbc, StockJdbc stock) {
        this.jdbc = jdbc;
        this.stock = stock;
    }

    @Override
    @Transactional
    public BigDecimal confirmar(Long pedidoId) {
        Map<String, Object> pedido = bloquear(pedidoId, EstadoPedido.CONFIRMADO);
        EstadoPedido estado = EstadoPedido.valueOf((String) pedido.get("ESTADO"));
        if (estado != EstadoPedido.CREADO) {
            throw new TransicionInvalidaException(estado, EstadoPedido.CONFIRMADO);
        }
        long tiendaId = ((Number) pedido.get("TIENDA_ID")).longValue();

        for (Map<String, Object> linea : lineas(pedidoId)) {
            stock.reservar(((Number) linea.get("PRODUCTO_ID")).longValue(), tiendaId,
                    ((Number) linea.get("CANTIDAD")).intValue());
        }

        BigDecimal subtotal = jdbc.queryForObject(
                "SELECT COALESCE(SUM(CANTIDAD * PRECIO_UNITARIO), 0) FROM LINEA_PEDIDO WHERE PEDIDO_ID = ?",
                BigDecimal.class, pedidoId);
        BigDecimal total = subtotal.multiply(BigDecimal.ONE.add(IVA)).setScale(2, RoundingMode.HALF_UP);

        jdbc.update("UPDATE PEDIDO SET TOTAL = ?, ESTADO = 'CONFIRMADO', CONFIRMADO_EN = CURRENT_TIMESTAMP "
                + "WHERE ID = ?", total, pedidoId);
        return total;
    }

    @Override
    @Transactional
    public void cancelar(Long pedidoId) {
        Map<String, Object> pedido = bloquear(pedidoId, EstadoPedido.CANCELADO);
        EstadoPedido estado = EstadoPedido.valueOf((String) pedido.get("ESTADO"));
        if (estado == EstadoPedido.CANCELADO) {
            throw new TransicionInvalidaException(estado, EstadoPedido.CANCELADO);
        }
        if (estado == EstadoPedido.CONFIRMADO) {
            long tiendaId = ((Number) pedido.get("TIENDA_ID")).longValue();
            for (Map<String, Object> linea : lineas(pedidoId)) {
                stock.liberar(((Number) linea.get("PRODUCTO_ID")).longValue(), tiendaId,
                        ((Number) linea.get("CANTIDAD")).intValue());
            }
        }
        jdbc.update("UPDATE PEDIDO SET ESTADO = 'CANCELADO' WHERE ID = ?", pedidoId);
    }

    /** Bloquea la fila del pedido; si no existe se comporta como el PL/SQL (error de transición desde CREADO). */
    private Map<String, Object> bloquear(Long pedidoId, EstadoPedido destino) {
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT ESTADO, TIENDA_ID FROM PEDIDO WHERE ID = ? FOR UPDATE", pedidoId);
        if (filas.isEmpty()) {
            throw new TransicionInvalidaException(EstadoPedido.CREADO, destino);
        }
        return filas.get(0);
    }

    private List<Map<String, Object>> lineas(Long pedidoId) {
        return jdbc.queryForList(
                "SELECT PRODUCTO_ID, CANTIDAD FROM LINEA_PEDIDO WHERE PEDIDO_ID = ? ORDER BY PRODUCTO_ID",
                pedidoId);
    }
}
