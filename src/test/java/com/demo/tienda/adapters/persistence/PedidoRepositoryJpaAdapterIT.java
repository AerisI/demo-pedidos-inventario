package com.demo.tienda.adapters.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.demo.tienda.adapters.OracleIntegrationTest;
import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("PedidoRepositoryJpaAdapter (Oracle real)")
class PedidoRepositoryJpaAdapterIT extends OracleIntegrationTest {

    @Autowired
    private PedidoRepository repositorio;

    @Test
    @DisplayName("guarda un pedido con líneas y lo relee con todos sus datos")
    void guardaYReleeUnPedidoConLineas() {
        Long tienda = idTienda(TIENDA_CENTRO);

        Pedido guardado = crearPedido(tienda, Map.of("SKU-0001", 3, "SKU-0002", 2));

        assertThat(guardado.id()).isNotNull();
        Pedido releido = repositorio.buscarPorId(guardado.id()).orElseThrow();
        assertThat(releido.tiendaId()).isEqualTo(tienda);
        assertThat(releido.estado()).isEqualTo(EstadoPedido.CREADO);
        assertThat(releido.creadoEn()).isNotNull();
        assertThat(releido.confirmadoEn()).isNull();
        assertThat(releido.lineas()).hasSize(2)
                .extracting(LineaPedido::productoId, LineaPedido::cantidad)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(idProducto("SKU-0001"), 3),
                        org.assertj.core.groups.Tuple.tuple(idProducto("SKU-0002"), 2));
        assertThat(releido.lineas()).extracting(LineaPedido::precioUnitario)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactlyInAnyOrder(precioProducto("SKU-0001"), precioProducto("SKU-0002"));
    }

    @Test
    @DisplayName("persiste los cambios de estado de un pedido existente")
    void actualizaElEstadoDeUnPedidoExistente() {
        Pedido guardado = crearPedido(idTienda(TIENDA_CENTRO), Map.of("SKU-0001", 1));

        guardado.marcarCancelado();
        repositorio.guardar(guardado);

        assertThat(repositorio.buscarPorId(guardado.id()).orElseThrow().estado())
                .isEqualTo(EstadoPedido.CANCELADO);
        assertThat(estadoEnBase(guardado.id())).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("lista solo los pedidos de la tienda indicada, con sus líneas")
    void listaPedidosPorTienda() {
        Long centro = idTienda(TIENDA_CENTRO);
        Long norte = idTienda(TIENDA_NORTE);
        Pedido p1 = crearPedido(centro, Map.of("SKU-0001", 1));
        Pedido p2 = crearPedido(centro, Map.of("SKU-0002", 2));
        crearPedido(norte, Map.of("SKU-0003", 1));

        assertThat(repositorio.listarPorTienda(centro))
                .extracting(Pedido::id)
                .containsExactlyInAnyOrder(p1.id(), p2.id());
        assertThat(repositorio.listarPorTienda(centro))
                .allSatisfy(p -> assertThat(p.lineas()).isNotEmpty());
    }

    @Test
    @DisplayName("buscarPorId devuelve vacío si el pedido no existe")
    void buscarPorIdInexistente() {
        assertThat(repositorio.buscarPorId(-1L)).isEmpty();
    }
}
