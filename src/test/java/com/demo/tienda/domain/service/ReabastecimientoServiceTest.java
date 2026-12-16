package com.demo.tienda.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.InventarioPort;
import com.demo.tienda.domain.ports.out.ProveedorPort;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReabastecimientoServiceTest {

    private static final Long TIENDA = 1L;
    private static final Long PRODUCTO = 10L;

    @Mock
    private CatalogoRepository catalogo;
    @Mock
    private ProveedorPort proveedor;
    @Mock
    private InventarioPort inventario;

    private ReabastecimientoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ReabastecimientoService(catalogo, proveedor, inventario);
    }

    private void tiendaExiste() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
    }

    private void productoExiste() {
        when(catalogo.buscarProducto(PRODUCTO))
                .thenReturn(Optional.of(new Producto(PRODUCTO, "SKU-77", "Cuaderno", BigDecimal.TEN, true)));
    }

    @Test
    void solicitarUsaElSkuDelProductoYDevuelveLaOrden() {
        tiendaExiste();
        productoExiste();
        OrdenReposicion orden = new OrdenReposicion("OC-1", "ACEPTADA", 3);
        when(proveedor.solicitarReposicion("SKU-77", 25)).thenReturn(orden);

        assertThat(servicio.solicitar(PRODUCTO, TIENDA, 25)).isEqualTo(orden);
        verify(proveedor).solicitarReposicion("SKU-77", 25);
    }

    @Test
    void solicitarConCantidadNoPositivaLanzaIllegalArgument() {
        assertThatThrownBy(() -> servicio.solicitar(PRODUCTO, TIENDA, 0))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(proveedor);
    }

    @Test
    void solicitarConProductoInexistenteLanzaRecursoNoEncontrado() {
        tiendaExiste();
        when(catalogo.buscarProducto(PRODUCTO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.solicitar(PRODUCTO, TIENDA, 5))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(proveedor);
    }

    @Test
    void solicitarConTiendaInexistenteLanzaRecursoNoEncontrado() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.solicitar(PRODUCTO, TIENDA, 5))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(proveedor);
    }

    @Test
    void registrarRecepcionReponeElInventario() {
        tiendaExiste();
        productoExiste();

        servicio.registrarRecepcion(PRODUCTO, TIENDA, 12);

        verify(inventario).reponer(PRODUCTO, TIENDA, 12);
    }

    @Test
    void registrarRecepcionConCantidadNoPositivaLanzaIllegalArgument() {
        assertThatThrownBy(() -> servicio.registrarRecepcion(PRODUCTO, TIENDA, -1))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventario);
    }

    @Test
    void registrarRecepcionConProductoInexistenteNoRepone() {
        tiendaExiste();
        when(catalogo.buscarProducto(PRODUCTO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrarRecepcion(PRODUCTO, TIENDA, 5))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(inventario);
    }
}
