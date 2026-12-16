package com.demo.tienda.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand.LineaSolicitada;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestionPedidosServiceTest {

    private static final Long TIENDA = 1L;
    private static final Long PRODUCTO = 10L;

    @Mock
    private PedidoRepository pedidos;
    @Mock
    private CatalogoRepository catalogo;
    @Mock
    private ProcesamientoPedidoPort procesamiento;

    private GestionPedidosService servicio;

    @BeforeEach
    void preparar() {
        servicio = new GestionPedidosService(pedidos, catalogo, procesamiento);
    }

    private static CrearPedidoCommand comando(int cantidad) {
        return new CrearPedidoCommand(TIENDA, List.of(new LineaSolicitada(PRODUCTO, cantidad)));
    }

    private static Pedido pedidoExistente(Long id, EstadoPedido estado, BigDecimal total) {
        return Pedido.reconstituir(id, TIENDA,
                List.of(new LineaPedido(PRODUCTO, 2, new BigDecimal("5.00"))),
                estado, total, Instant.now(), null);
    }

    @Test
    void crearConTiendaInexistenteLanzaRecursoNoEncontrado() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(comando(1)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(pedidos, never()).guardar(any());
    }

    @Test
    void crearConProductoInexistenteLanzaRecursoNoEncontrado() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
        when(catalogo.buscarProducto(PRODUCTO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(comando(1)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(pedidos, never()).guardar(any());
    }

    @Test
    void crearConProductoInactivoLanzaPedidoInvalido() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
        when(catalogo.buscarProducto(PRODUCTO))
                .thenReturn(Optional.of(new Producto(PRODUCTO, "SKU-1", "Lápiz", new BigDecimal("2.50"), false)));

        assertThatThrownBy(() -> servicio.crear(comando(1)))
                .isInstanceOf(PedidoInvalidoException.class);
        verify(pedidos, never()).guardar(any());
    }

    @Test
    void crearSinLineasLanzaPedidoInvalido() {
        assertThatThrownBy(() -> servicio.crear(new CrearPedidoCommand(TIENDA, List.of())))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    void crearConCantidadNoPositivaLanzaPedidoInvalido() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
        when(catalogo.buscarProducto(PRODUCTO))
                .thenReturn(Optional.of(new Producto(PRODUCTO, "SKU-1", "Lápiz", new BigDecimal("2.50"), true)));

        assertThatThrownBy(() -> servicio.crear(comando(0)))
                .isInstanceOf(PedidoInvalidoException.class);
    }

    @Test
    void crearTomaElPrecioDelCatalogoYGuarda() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
        when(catalogo.buscarProducto(PRODUCTO))
                .thenReturn(Optional.of(new Producto(PRODUCTO, "SKU-1", "Lápiz", new BigDecimal("2.50"), true)));
        when(pedidos.guardar(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        Pedido creado = servicio.crear(comando(4));

        ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidos).guardar(captor.capture());
        Pedido guardado = captor.getValue();
        assertThat(guardado.estado()).isEqualTo(EstadoPedido.CREADO);
        assertThat(guardado.tiendaId()).isEqualTo(TIENDA);
        assertThat(guardado.lineas()).singleElement().satisfies(linea -> {
            assertThat(linea.productoId()).isEqualTo(PRODUCTO);
            assertThat(linea.cantidad()).isEqualTo(4);
            assertThat(linea.precioUnitario()).isEqualByComparingTo("2.50");
        });
        assertThat(creado).isSameAs(guardado);
    }

    @Test
    void confirmarDelegaEnElProcesamientoYDevuelveElPedidoReleido() {
        Pedido antes = pedidoExistente(7L, EstadoPedido.CREADO, BigDecimal.ZERO);
        Pedido despues = pedidoExistente(7L, EstadoPedido.CONFIRMADO, new BigDecimal("11.90"));
        when(pedidos.buscarPorId(7L)).thenReturn(Optional.of(antes), Optional.of(despues));
        when(procesamiento.confirmar(7L)).thenReturn(new BigDecimal("11.90"));

        Pedido resultado = servicio.confirmar(7L);

        verify(procesamiento).confirmar(7L);
        assertThat(resultado.estado()).isEqualTo(EstadoPedido.CONFIRMADO);
        assertThat(resultado.total()).isEqualByComparingTo("11.90");
    }

    @Test
    void confirmarPropagaStockInsuficiente() {
        when(pedidos.buscarPorId(7L)).thenReturn(Optional.of(pedidoExistente(7L, EstadoPedido.CREADO, BigDecimal.ZERO)));
        when(procesamiento.confirmar(7L)).thenThrow(new StockInsuficienteException(PRODUCTO, TIENDA, 2, 0));

        assertThatThrownBy(() -> servicio.confirmar(7L))
                .isInstanceOf(StockInsuficienteException.class);
    }

    @Test
    void confirmarPedidoInexistenteNoLlamaAlProcesamiento() {
        when(pedidos.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.confirmar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(procesamiento, never()).confirmar(any());
    }

    @Test
    void cancelarDelegaEnElProcesamientoYDevuelveElPedidoReleido() {
        Pedido antes = pedidoExistente(7L, EstadoPedido.CONFIRMADO, new BigDecimal("11.90"));
        Pedido despues = pedidoExistente(7L, EstadoPedido.CANCELADO, new BigDecimal("11.90"));
        when(pedidos.buscarPorId(7L)).thenReturn(Optional.of(antes), Optional.of(despues));

        Pedido resultado = servicio.cancelar(7L);

        verify(procesamiento).cancelar(7L);
        assertThat(resultado.estado()).isEqualTo(EstadoPedido.CANCELADO);
    }

    @Test
    void consultarPedidoInexistenteLanzaRecursoNoEncontrado() {
        when(pedidos.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.consultar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void listarPorTiendaDevuelveLosPedidosDelRepositorio() {
        List<Pedido> esperados = List.of(pedidoExistente(1L, EstadoPedido.CREADO, BigDecimal.ZERO));
        when(pedidos.listarPorTienda(TIENDA)).thenReturn(esperados);

        assertThat(servicio.listarPorTienda(TIENDA)).isEqualTo(esperados);
    }
}
