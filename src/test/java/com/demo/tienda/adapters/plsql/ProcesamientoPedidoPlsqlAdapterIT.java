package com.demo.tienda.adapters.plsql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.demo.tienda.adapters.OracleIntegrationTest;
import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Ejercita el PL/SQL real (PKG_PEDIDOS y PKG_INVENTARIO) sobre Oracle. */
@DisplayName("ProcesamientoPedidoPlsqlAdapter (Oracle real)")
class ProcesamientoPedidoPlsqlAdapterIT extends OracleIntegrationTest {

    @Autowired
    private ProcesamientoPedidoPort procesamiento;

    @Test
    @DisplayName("confirmar descuenta el stock y guarda el total con IVA del 19 %")
    void confirmarDescuentaStockYCalculaTotalConIva() {
        Long tienda = idTienda(TIENDA_CENTRO);
        // 2 x 4500 + 1 x 6200 = 15200; con IVA 19 % = 18088.00
        Pedido pedido = crearPedido(tienda, Map.of("SKU-0001", 2, "SKU-0002", 1));

        BigDecimal total = procesamiento.confirmar(pedido.id());

        assertThat(total).isEqualByComparingTo("18088.00");
        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL - 2);
        assertThat(stockActual("SKU-0002", tienda)).isEqualTo(STOCK_INICIAL - 1);
        Pedido confirmado = pedidoRepository.buscarPorId(pedido.id()).orElseThrow();
        assertThat(confirmado.estado()).isEqualTo(EstadoPedido.CONFIRMADO);
        assertThat(confirmado.total()).isEqualByComparingTo("18088.00");
        assertThat(confirmado.confirmadoEn()).isNotNull();
    }

    @Test
    @DisplayName("confirmar sin stock lanza StockInsuficienteException y no deja cambios parciales")
    void confirmarSinStockNoDejaCambiosParciales() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0002", tienda, 1, STOCK_MINIMO);
        // Las líneas se procesan por PRODUCTO_ID: SKU-0001 (ok) antes que SKU-0002 (sin stock).
        Map<String, Integer> lineas = new LinkedHashMap<>();
        lineas.put("SKU-0001", 5);
        lineas.put("SKU-0002", 50);
        Pedido pedido = crearPedido(tienda, lineas);

        assertThatThrownBy(() -> procesamiento.confirmar(pedido.id()))
                .isInstanceOf(StockInsuficienteException.class);

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL);
        assertThat(stockActual("SKU-0002", tienda)).isEqualTo(1);
        assertThat(estadoEnBase(pedido.id())).isEqualTo("CREADO");
        assertThat(alertasAbiertas()).isZero();
    }

    @Test
    @DisplayName("al bajar del mínimo se crea una alerta, sin duplicarla en la siguiente reserva")
    void bajarDelMinimoCreaAlertaUnica() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0001", tienda, 12, 10);

        procesamiento.confirmar(crearPedido(tienda, Map.of("SKU-0001", 5)).id());

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(7);
        assertThat(jdbc.queryForList(
                "SELECT CANTIDAD_ACTUAL FROM ALERTA_STOCK WHERE PRODUCTO_ID = ? AND TIENDA_ID = ? AND ATENDIDA = 'N'",
                Integer.class, idProducto("SKU-0001"), tienda)).containsExactly(7);

        procesamiento.confirmar(crearPedido(tienda, Map.of("SKU-0001", 1)).id());

        assertThat(alertasAbiertas()).isEqualTo(1);
    }

    @Test
    @DisplayName("quedar justo en el mínimo no genera alerta")
    void quedarEnElMinimoNoGeneraAlerta() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0001", tienda, 15, 10);

        procesamiento.confirmar(crearPedido(tienda, Map.of("SKU-0001", 5)).id());

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(10);
        assertThat(alertasAbiertas()).isZero();
    }

    @Test
    @DisplayName("cancelar un pedido confirmado devuelve el stock")
    void cancelarPedidoConfirmadoDevuelveStock() {
        Long tienda = idTienda(TIENDA_CENTRO);
        Pedido pedido = crearPedido(tienda, Map.of("SKU-0001", 4));
        procesamiento.confirmar(pedido.id());
        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL - 4);

        procesamiento.cancelar(pedido.id());

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL);
        assertThat(estadoEnBase(pedido.id())).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("cancelar un pedido sin confirmar no toca el stock")
    void cancelarPedidoCreadoNoTocaStock() {
        Long tienda = idTienda(TIENDA_CENTRO);
        Pedido pedido = crearPedido(tienda, Map.of("SKU-0001", 4));

        procesamiento.cancelar(pedido.id());

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL);
        assertThat(estadoEnBase(pedido.id())).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("confirmar dos veces lanza TransicionInvalidaException y no descuenta dos veces")
    void confirmarDosVecesFalla() {
        Long tienda = idTienda(TIENDA_CENTRO);
        Pedido pedido = crearPedido(tienda, Map.of("SKU-0001", 3));
        procesamiento.confirmar(pedido.id());

        assertThatThrownBy(() -> procesamiento.confirmar(pedido.id()))
                .isInstanceOf(TransicionInvalidaException.class);

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(STOCK_INICIAL - 3);
    }

    @Test
    @DisplayName("cancelar dos veces lanza TransicionInvalidaException")
    void cancelarDosVecesFalla() {
        Pedido pedido = crearPedido(idTienda(TIENDA_CENTRO), Map.of("SKU-0001", 1));
        procesamiento.cancelar(pedido.id());

        assertThatThrownBy(() -> procesamiento.cancelar(pedido.id()))
                .isInstanceOf(TransicionInvalidaException.class);
    }
}
