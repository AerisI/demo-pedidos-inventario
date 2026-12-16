package com.demo.tienda.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Pedido")
class PedidoTest {

    private static final Long TIENDA_ID = 1L;
    private static final BigDecimal TOTAL_CALCULADO = new BigDecimal("11900.00");

    private static LineaPedido linea() {
        return new LineaPedido(10L, 2, new BigDecimal("5000.00"));
    }

    private static Pedido pedidoNuevo() {
        return Pedido.nuevo(TIENDA_ID, List.of(linea()));
    }

    private static Pedido pedidoEn(EstadoPedido estado) {
        return Pedido.reconstituir(99L, TIENDA_ID, List.of(linea()), estado,
                BigDecimal.ZERO, Instant.now(), null);
    }

    @Test
    @DisplayName("nuevo crea un pedido CREADO con total cero y sin confirmar")
    void nuevoCreaPedidoEnEstadoCreado() {
        Pedido pedido = pedidoNuevo();

        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CREADO);
        assertThat(pedido.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(pedido.id()).isNull();
        assertThat(pedido.tiendaId()).isEqualTo(TIENDA_ID);
        assertThat(pedido.creadoEn()).isNotNull();
        assertThat(pedido.confirmadoEn()).isNull();
        assertThat(pedido.lineas()).containsExactly(linea());
    }

    @Test
    @DisplayName("nuevo hace una copia inmutable de las líneas recibidas")
    void nuevoCopiaLasLineas() {
        List<LineaPedido> original = new ArrayList<>(List.of(linea()));
        Pedido pedido = Pedido.nuevo(TIENDA_ID, original);

        original.add(linea());

        assertThat(pedido.lineas()).hasSize(1);
        assertThatThrownBy(() -> pedido.lineas().add(linea()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("nuevo acepta varias líneas")
    void nuevoAceptaVariasLineas() {
        Pedido pedido = Pedido.nuevo(TIENDA_ID,
                List.of(linea(), new LineaPedido(11L, 1, new BigDecimal("100.00"))));

        assertThat(pedido.lineas()).hasSize(2);
    }

    @Test
    @DisplayName("nuevo rechaza una lista de líneas vacía")
    void nuevoRechazaListaVacia() {
        assertThatThrownBy(() -> Pedido.nuevo(TIENDA_ID, List.of()))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    @DisplayName("nuevo rechaza una lista de líneas nula")
    void nuevoRechazaListaNula() {
        assertThatThrownBy(() -> Pedido.nuevo(TIENDA_ID, null))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    @DisplayName("nuevo rechaza una tienda nula")
    void nuevoRechazaTiendaNula() {
        assertThatThrownBy(() -> Pedido.nuevo(null, List.of(linea())))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    @DisplayName("nuevo rechaza una línea nula dentro de la lista")
    void nuevoRechazaLineaNula() {
        List<LineaPedido> conNula = Arrays.asList(linea(), null);

        assertThatThrownBy(() -> Pedido.nuevo(TIENDA_ID, conNula))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    // La validación de cantidad <= 0 la hace el constructor de LineaPedido, por lo que
    // un Pedido nunca llega a recibir una línea con cantidad no positiva: el borde se
    // prueba al construir la línea que se le pasaría al pedido.
    @ParameterizedTest(name = "cantidad {0} es rechazada")
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    @DisplayName("una línea con cantidad menor o igual que cero no puede formar parte de un pedido")
    void lineaConCantidadNoPositivaEsRechazada(int cantidad) {
        assertThatThrownBy(() -> Pedido.nuevo(TIENDA_ID,
                List.of(new LineaPedido(10L, cantidad, new BigDecimal("5000.00")))))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    @DisplayName("la cantidad mínima válida (1) se acepta")
    void cantidadUnoEsValida() {
        Pedido pedido = Pedido.nuevo(TIENDA_ID,
                List.of(new LineaPedido(10L, 1, new BigDecimal("1.00"))));

        assertThat(pedido.lineas()).hasSize(1);
    }

    @Test
    @DisplayName("marcarConfirmado desde CREADO confirma, guarda el total y la fecha")
    void confirmarDesdeCreado() {
        Pedido pedido = pedidoNuevo();

        pedido.marcarConfirmado(TOTAL_CALCULADO);

        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CONFIRMADO);
        assertThat(pedido.total()).isEqualByComparingTo(TOTAL_CALCULADO);
        assertThat(pedido.confirmadoEn()).isNotNull();
    }

    @Test
    @DisplayName("marcarCancelado desde CREADO cancela el pedido")
    void cancelarDesdeCreado() {
        Pedido pedido = pedidoNuevo();

        pedido.marcarCancelado();

        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CANCELADO);
    }

    @Test
    @DisplayName("marcarCancelado desde CONFIRMADO cancela el pedido")
    void cancelarDesdeConfirmado() {
        Pedido pedido = pedidoNuevo();
        pedido.marcarConfirmado(TOTAL_CALCULADO);

        pedido.marcarCancelado();

        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CANCELADO);
    }

    @Test
    @DisplayName("marcarConfirmado desde CONFIRMADO falla y no altera el pedido")
    void confirmarDesdeConfirmadoFalla() {
        Pedido pedido = pedidoEn(EstadoPedido.CONFIRMADO);

        assertThatThrownBy(() -> pedido.marcarConfirmado(TOTAL_CALCULADO))
                .isInstanceOfSatisfying(TransicionInvalidaException.class, e -> {
                    assertThat(e.origen()).isEqualTo(EstadoPedido.CONFIRMADO);
                    assertThat(e.destino()).isEqualTo(EstadoPedido.CONFIRMADO);
                });
        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CONFIRMADO);
        assertThat(pedido.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(pedido.confirmadoEn()).isNull();
    }

    @Test
    @DisplayName("marcarConfirmado desde CANCELADO falla y no altera el pedido")
    void confirmarDesdeCanceladoFalla() {
        Pedido pedido = pedidoEn(EstadoPedido.CANCELADO);

        assertThatThrownBy(() -> pedido.marcarConfirmado(TOTAL_CALCULADO))
                .isInstanceOfSatisfying(TransicionInvalidaException.class, e -> {
                    assertThat(e.origen()).isEqualTo(EstadoPedido.CANCELADO);
                    assertThat(e.destino()).isEqualTo(EstadoPedido.CONFIRMADO);
                });
        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CANCELADO);
        assertThat(pedido.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(pedido.confirmadoEn()).isNull();
    }

    @Test
    @DisplayName("marcarCancelado desde CANCELADO falla")
    void cancelarDesdeCanceladoFalla() {
        Pedido pedido = pedidoEn(EstadoPedido.CANCELADO);

        assertThatThrownBy(pedido::marcarCancelado)
                .isInstanceOfSatisfying(TransicionInvalidaException.class, e -> {
                    assertThat(e.origen()).isEqualTo(EstadoPedido.CANCELADO);
                    assertThat(e.destino()).isEqualTo(EstadoPedido.CANCELADO);
                });
        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CANCELADO);
    }

    @Test
    @DisplayName("reconstituir conserva todos los datos recibidos")
    void reconstituirConservaDatos() {
        Instant creado = Instant.parse("2026-01-01T10:00:00Z");
        Instant confirmado = Instant.parse("2026-01-01T11:00:00Z");

        Pedido pedido = Pedido.reconstituir(7L, TIENDA_ID, List.of(linea()),
                EstadoPedido.CONFIRMADO, TOTAL_CALCULADO, creado, confirmado);

        assertThat(pedido.id()).isEqualTo(7L);
        assertThat(pedido.tiendaId()).isEqualTo(TIENDA_ID);
        assertThat(pedido.estado()).isEqualTo(EstadoPedido.CONFIRMADO);
        assertThat(pedido.total()).isEqualByComparingTo(TOTAL_CALCULADO);
        assertThat(pedido.creadoEn()).isEqualTo(creado);
        assertThat(pedido.confirmadoEn()).isEqualTo(confirmado);
    }
}
