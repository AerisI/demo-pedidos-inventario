package com.demo.tienda.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.InventarioPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConsultaInventarioServiceTest {

    private static final Long TIENDA = 1L;
    private static final Long PRODUCTO = 10L;

    @Mock
    private InventarioPort inventario;
    @Mock
    private CatalogoRepository catalogo;

    private ConsultaInventarioService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ConsultaInventarioService(inventario, catalogo);
    }

    private void tiendaExiste() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.of(new Tienda(TIENDA, "Centro", "Bogotá")));
    }

    private void productoExiste() {
        when(catalogo.buscarProducto(PRODUCTO))
                .thenReturn(Optional.of(new Producto(PRODUCTO, "SKU-1", "Lápiz", BigDecimal.ONE, true)));
    }

    @Test
    void disponibilidadDevuelveLasExistencias() {
        productoExiste();
        tiendaExiste();
        Disponibilidad esperada = new Disponibilidad(PRODUCTO, TIENDA, 15);
        when(inventario.disponibilidad(PRODUCTO, TIENDA)).thenReturn(esperada);

        assertThat(servicio.disponibilidad(PRODUCTO, TIENDA)).isEqualTo(esperada);
    }

    @Test
    void disponibilidadConProductoInexistenteLanzaRecursoNoEncontrado() {
        when(catalogo.buscarProducto(PRODUCTO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.disponibilidad(PRODUCTO, TIENDA))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(inventario);
    }

    @Test
    void disponibilidadConTiendaInexistenteLanzaRecursoNoEncontrado() {
        productoExiste();
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.disponibilidad(PRODUCTO, TIENDA))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(inventario);
    }

    @Test
    void inventarioDeTiendaDevuelveLasExistencias() {
        tiendaExiste();
        List<Disponibilidad> esperado = List.of(new Disponibilidad(PRODUCTO, TIENDA, 3));
        when(inventario.inventarioDeTienda(TIENDA)).thenReturn(esperado);

        assertThat(servicio.inventarioDeTienda(TIENDA)).isEqualTo(esperado);
    }

    @Test
    void inventarioDeTiendaInexistenteLanzaRecursoNoEncontrado() {
        when(catalogo.buscarTienda(TIENDA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.inventarioDeTienda(TIENDA))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(inventario, never()).inventarioDeTienda(TIENDA);
    }

    @Test
    void alertasAbiertasDelegaEnElInventario() {
        List<AlertaStock> alertas = List.of(new AlertaStock(1L, PRODUCTO, TIENDA, 2, 5, Instant.now(), false));
        when(inventario.alertasAbiertas()).thenReturn(alertas);

        assertThat(servicio.alertasAbiertas()).isEqualTo(alertas);
    }
}
