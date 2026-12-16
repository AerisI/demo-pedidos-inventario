package com.demo.tienda.adapters.plsql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.demo.tienda.adapters.OracleIntegrationTest;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.ports.out.InventarioPort;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Ejercita PKG_INVENTARIO real sobre Oracle. */
@DisplayName("InventarioPlsqlAdapter (Oracle real)")
class InventarioPlsqlAdapterIT extends OracleIntegrationTest {

    @Autowired
    private InventarioPort inventario;

    @Autowired
    private ProcesamientoPedidoPort procesamiento;

    @Test
    @DisplayName("disponibilidad devuelve el stock de la tienda")
    void disponibilidadDevuelveElStock() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0001", tienda, 37, STOCK_MINIMO);

        Disponibilidad d = inventario.disponibilidad(idProducto("SKU-0001"), tienda);

        assertThat(d.cantidad()).isEqualTo(37);
        assertThat(d.productoId()).isEqualTo(idProducto("SKU-0001"));
        assertThat(d.tiendaId()).isEqualTo(tienda);
    }

    @Test
    @DisplayName("disponibilidad es cero si no existe fila de stock")
    void disponibilidadEsCeroSinFila() {
        assertThat(inventario.disponibilidad(-1L, idTienda(TIENDA_CENTRO)).cantidad()).isZero();
    }

    @Test
    @DisplayName("inventarioDeTienda lista el stock de todos los productos de esa tienda")
    void inventarioDeTienda() {
        Long tienda = idTienda(TIENDA_NORTE);

        assertThat(inventario.inventarioDeTienda(tienda))
                .hasSize(20)
                .allMatch(d -> d.tiendaId().equals(tienda))
                .allMatch(d -> d.cantidad() == STOCK_INICIAL);
    }

    @Test
    @DisplayName("reponer suma stock y cierra las alertas abiertas del producto y la tienda")
    void reponerSumaStockYCierraAlertas() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0001", tienda, 12, 10);
        procesamiento.confirmar(crearPedido(tienda, Map.of("SKU-0001", 5)).id());
        assertThat(inventario.alertasAbiertas()).hasSize(1);

        inventario.reponer(idProducto("SKU-0001"), tienda, 50);

        assertThat(stockActual("SKU-0001", tienda)).isEqualTo(57);
        assertThat(inventario.alertasAbiertas()).isEmpty();
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM ALERTA_STOCK WHERE ATENDIDA = 'S'", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("alertasAbiertas devuelve los datos de la alerta generada")
    void alertasAbiertasDevuelveDatos() {
        Long tienda = idTienda(TIENDA_CENTRO);
        fijarStock("SKU-0001", tienda, 12, 10);
        procesamiento.confirmar(crearPedido(tienda, Map.of("SKU-0001", 5)).id());

        assertThat(inventario.alertasAbiertas()).singleElement().satisfies(a -> {
            assertThat(a.productoId()).isEqualTo(idProducto("SKU-0001"));
            assertThat(a.tiendaId()).isEqualTo(tienda);
            assertThat(a.cantidadActual()).isEqualTo(7);
            assertThat(a.stockMinimo()).isEqualTo(10);
            assertThat(a.atendida()).isFalse();
            assertThat(a.creadaEn()).isNotNull();
        });
    }

    @Test
    @DisplayName("reponer sobre un producto sin fila de stock falla con error de dominio")
    void reponerSinFilaFalla() {
        Long tienda = idTienda(TIENDA_CENTRO);

        assertThatThrownBy(() -> inventario.reponer(-1L, tienda, 5))
                .isInstanceOf(StockInsuficienteException.class);
    }
}
