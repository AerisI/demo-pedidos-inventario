package com.demo.tienda.entrypoints.rest;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InventarioController.class)
@Import(ManejadorErroresRest.class)
class InventarioControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ConsultarInventarioUseCase inventario;

    @Test
    @DisplayName("GET /disponibilidad devuelve 200 con las existencias")
    void disponibilidad() throws Exception {
        when(inventario.disponibilidad(5L, 1L)).thenReturn(new Disponibilidad(5L, 1L, 7));

        mvc.perform(get("/api/inventario/disponibilidad").param("productoId", "5").param("tiendaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productoId").value(5))
                .andExpect(jsonPath("$.tiendaId").value(1))
                .andExpect(jsonPath("$.cantidad").value(7));

        verify(inventario).disponibilidad(5L, 1L);
        verifyNoMoreInteractions(inventario);
    }

    @Test
    @DisplayName("GET /disponibilidad devuelve 404 ProblemDetail si el producto no existe")
    void disponibilidadInexistente() throws Exception {
        when(inventario.disponibilidad(404L, 1L)).thenThrow(new RecursoNoEncontradoException("Producto", 404L));

        mvc.perform(get("/api/inventario/disponibilidad").param("productoId", "404").param("tiendaId", "1"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Producto no encontrado: 404"));
    }

    @Test
    @DisplayName("GET /disponibilidad sin parámetro devuelve 400 ProblemDetail")
    void disponibilidadSinParametro() throws Exception {
        mvc.perform(get("/api/inventario/disponibilidad").param("productoId", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(inventario);
    }

    @Test
    @DisplayName("GET /disponibilidad con parámetro no numérico devuelve 400 ProblemDetail")
    void disponibilidadConTipoInvalido() throws Exception {
        mvc.perform(get("/api/inventario/disponibilidad").param("productoId", "abc").param("tiendaId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Solicitud inválida"));

        verifyNoInteractions(inventario);
    }

    @Test
    @DisplayName("GET /api/inventario?tiendaId= devuelve el inventario de la tienda")
    void inventarioDeTienda() throws Exception {
        when(inventario.inventarioDeTienda(1L))
                .thenReturn(List.of(new Disponibilidad(5L, 1L, 7), new Disponibilidad(6L, 1L, 0)));

        mvc.perform(get("/api/inventario").param("tiendaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].cantidad").value(0));
    }

    @Test
    @DisplayName("GET /api/inventario/alertas devuelve las alertas abiertas")
    void alertas() throws Exception {
        when(inventario.alertasAbiertas()).thenReturn(
                List.of(new AlertaStock(1L, 5L, 1L, 2, 5, Instant.parse("2026-01-01T10:00:00Z"), false)));

        mvc.perform(get("/api/inventario/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productoId").value(5))
                .andExpect(jsonPath("$[0].cantidadActual").value(2))
                .andExpect(jsonPath("$[0].atendida").value(false));
    }
}
