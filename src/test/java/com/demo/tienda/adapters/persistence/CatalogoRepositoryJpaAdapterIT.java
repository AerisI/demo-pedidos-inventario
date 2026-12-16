package com.demo.tienda.adapters.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.demo.tienda.adapters.OracleIntegrationTest;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

// Estas pruebas solo leen la semilla (V3) y ninguna prueba modifica productos ni tiendas,
// por lo que la caché "catalogo" nunca queda obsoleta entre pruebas.
@DisplayName("CatalogoRepositoryJpaAdapter (Oracle real)")
class CatalogoRepositoryJpaAdapterIT extends OracleIntegrationTest {

    @Autowired
    private CatalogoRepository catalogo;

    @Test
    @DisplayName("lista solo los productos activos de la semilla")
    void listaProductosActivos() {
        assertThat(catalogo.listarProductosActivos())
                .hasSize(19)
                .allMatch(Producto::activo)
                .extracting(Producto::sku)
                .doesNotContain("SKU-0020");
    }

    @Test
    @DisplayName("lista las tres tiendas de la semilla")
    void listaTiendas() {
        assertThat(catalogo.listarTiendas())
                .extracting(Tienda::nombre)
                .containsExactlyInAnyOrder(TIENDA_CENTRO, TIENDA_NORTE, "Tienda Sur");
    }

    @Test
    @DisplayName("busca un producto existente por id")
    void buscaProductoExistente() {
        Producto producto = catalogo.buscarProducto(idProducto("SKU-0001")).orElseThrow();

        assertThat(producto.sku()).isEqualTo("SKU-0001");
        assertThat(producto.nombre()).isEqualTo("Arroz blanco 1 kg");
        assertThat(producto.precio()).isEqualByComparingTo("4500.00");
        assertThat(producto.activo()).isTrue();
    }

    @Test
    @DisplayName("el producto descontinuado se encuentra por id pero figura inactivo")
    void productoInactivoSeEncuentraPorId() {
        assertThat(catalogo.buscarProducto(idProducto("SKU-0020")))
                .hasValueSatisfying(p -> assertThat(p.activo()).isFalse());
    }

    @Test
    @DisplayName("busca una tienda por id y devuelve vacío si no existe")
    void buscaTienda() {
        assertThat(catalogo.buscarTienda(idTienda(TIENDA_CENTRO)))
                .hasValueSatisfying(t -> assertThat(t.ciudad()).isEqualTo("Bogotá"));
        assertThat(catalogo.buscarTienda(-1L)).isEmpty();
        assertThat(catalogo.buscarProducto(-1L)).isEmpty();
    }
}
