package com.demo.tienda.entrypoints.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Prueba unitaria sin Spring: el servicio SOAP solo traduce y delega en el puerto primario. */
class DisponibilidadWsImplTest {

    private ConsultarInventarioUseCase inventario;
    private DisponibilidadWsImpl servicio;

    @BeforeEach
    void preparar() {
        inventario = mock(ConsultarInventarioUseCase.class);
        servicio = new DisponibilidadWsImpl(inventario);
    }

    @Test
    @DisplayName("Con existencias, disponible es true y se copian los datos")
    void conExistencias() throws Exception {
        when(inventario.disponibilidad(5L, 1L)).thenReturn(new Disponibilidad(5L, 1L, 12));

        DisponibilidadResponse respuesta = servicio.consultarDisponibilidad(5L, 1L);

        assertThat(respuesta.getProductoId()).isEqualTo(5L);
        assertThat(respuesta.getTiendaId()).isEqualTo(1L);
        assertThat(respuesta.getCantidad()).isEqualTo(12);
        assertThat(respuesta.isDisponible()).isTrue();
        verify(inventario).disponibilidad(5L, 1L);
        verifyNoMoreInteractions(inventario);
    }

    @Test
    @DisplayName("Con cantidad 0, disponible es false")
    void sinExistencias() throws Exception {
        when(inventario.disponibilidad(5L, 1L)).thenReturn(new Disponibilidad(5L, 1L, 0));

        DisponibilidadResponse respuesta = servicio.consultarDisponibilidad(5L, 1L);

        assertThat(respuesta.getCantidad()).isZero();
        assertThat(respuesta.isDisponible()).isFalse();
    }

    @Test
    @DisplayName("RecursoNoEncontradoException se traduce a RecursoNoEncontradoFault conservando mensaje y causa")
    void recursoNoEncontrado() {
        RecursoNoEncontradoException causa = new RecursoNoEncontradoException("Producto", 404L);
        when(inventario.disponibilidad(404L, 1L)).thenThrow(causa);

        assertThatThrownBy(() -> servicio.consultarDisponibilidad(404L, 1L))
                .isInstanceOf(RecursoNoEncontradoFault.class)
                .hasMessage("Producto no encontrado: 404")
                .hasCause(causa);
    }
}
