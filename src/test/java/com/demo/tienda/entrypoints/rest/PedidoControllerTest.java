package com.demo.tienda.entrypoints.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** El controlador solo traduce HTTP a llamadas del puerto primario y las respuestas de vuelta. */
@WebMvcTest(PedidoController.class)
@Import(ManejadorErroresRest.class)
class PedidoControllerTest {

    private static final MediaType PROBLEMA = MediaType.APPLICATION_PROBLEM_JSON;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GestionarPedidosUseCase pedidos;

    private static Pedido pedidoCreado() {
        return Pedido.reconstituir(10L, 1L,
                List.of(new LineaPedido(5L, 2, new BigDecimal("10.00"))),
                EstadoPedido.CREADO, BigDecimal.ZERO, Instant.parse("2026-01-01T10:00:00Z"), null);
    }

    private static Pedido pedidoConfirmado() {
        return Pedido.reconstituir(10L, 1L,
                List.of(new LineaPedido(5L, 2, new BigDecimal("10.00"))),
                EstadoPedido.CONFIRMADO, new BigDecimal("23.80"),
                Instant.parse("2026-01-01T10:00:00Z"), Instant.parse("2026-01-01T10:05:00Z"));
    }

    @Test
    @DisplayName("POST /api/pedidos devuelve 201 con Location y delega el comando")
    void crearDevuelve201() throws Exception {
        when(pedidos.crear(any())).thenReturn(pedidoCreado());

        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tiendaId\":1,\"lineas\":[{\"productoId\":5,\"cantidad\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/pedidos/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("CREADO"))
                .andExpect(jsonPath("$.lineas[0].productoId").value(5));

        ArgumentCaptor<CrearPedidoCommand> captor = ArgumentCaptor.forClass(CrearPedidoCommand.class);
        verify(pedidos).crear(captor.capture());
        assertThat(captor.getValue().tiendaId()).isEqualTo(1L);
        assertThat(captor.getValue().lineas())
                .containsExactly(new CrearPedidoCommand.LineaSolicitada(5L, 2));
        verifyNoMoreInteractions(pedidos);
    }

    @Test
    @DisplayName("POST /api/pedidos con cuerpo inválido devuelve 400 ProblemDetail y no llega al dominio")
    void crearConCuerpoInvalidoDevuelve400() throws Exception {
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lineas\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEMA))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"))
                .andExpect(jsonPath("$.errores").isArray());

        verifyNoInteractions(pedidos);
    }

    @Test
    @DisplayName("POST /api/pedidos con JSON ilegible devuelve 400 ProblemDetail")
    void crearConJsonIlegibleDevuelve400() throws Exception {
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEMA))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(pedidos);
    }

    @Test
    @DisplayName("GET /api/pedidos/{id} devuelve 404 ProblemDetail si no existe")
    void consultarInexistenteDevuelve404() throws Exception {
        when(pedidos.consultar(99L)).thenThrow(new RecursoNoEncontradoException("Pedido", 99L));

        mvc.perform(get("/api/pedidos/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEMA))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.detail").value("Pedido no encontrado: 99"));
    }

    @Test
    @DisplayName("POST /api/pedidos/{id}/confirmar devuelve 200 con el pedido mapeado")
    void confirmarDevuelve200() throws Exception {
        when(pedidos.confirmar(10L)).thenReturn(pedidoConfirmado());

        mvc.perform(post("/api/pedidos/10/confirmar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"))
                .andExpect(jsonPath("$.total").value(23.80));

        verify(pedidos).confirmar(10L);
        verifyNoMoreInteractions(pedidos);
    }

    @Test
    @DisplayName("Confirmar con stock insuficiente devuelve 409 ProblemDetail")
    void confirmarSinStockDevuelve409() throws Exception {
        when(pedidos.confirmar(10L)).thenThrow(new StockInsuficienteException(5L, 1L, 3, 1));

        mvc.perform(post("/api/pedidos/10/confirmar"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(PROBLEMA))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflicto con el estado actual"))
                .andExpect(jsonPath("$.detail").value(
                        "Stock insuficiente del producto 5 en la tienda 1: solicitado 3, disponible 1"));
    }

    @Test
    @DisplayName("Cancelar con transición inválida devuelve 409 ProblemDetail")
    void cancelarConTransicionInvalidaDevuelve409() throws Exception {
        when(pedidos.cancelar(10L))
                .thenThrow(new TransicionInvalidaException(EstadoPedido.CANCELADO, EstadoPedido.CANCELADO));

        mvc.perform(post("/api/pedidos/10/cancelar"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(PROBLEMA))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("GET /api/pedidos?tiendaId= lista los pedidos de la tienda")
    void listarPorTienda() throws Exception {
        when(pedidos.listarPorTienda(1L)).thenReturn(List.of(pedidoCreado(), pedidoConfirmado()));

        mvc.perform(get("/api/pedidos").param("tiendaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].estado").value("CONFIRMADO"));

        verify(pedidos).listarPorTienda(1L);
    }
}
