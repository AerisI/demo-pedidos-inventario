package com.demo.tienda.entrypoints.rest;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReabastecimientoController.class)
@Import(ManejadorErroresRest.class)
class ReabastecimientoControllerTest {

    private static final String CUERPO_VALIDO = "{\"productoId\":5,\"tiendaId\":1,\"cantidad\":50}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReabastecerUseCase reabastecimiento;

    @Test
    @DisplayName("POST /api/reposiciones devuelve 201 con la orden del proveedor")
    void solicitarDevuelve201() throws Exception {
        when(reabastecimiento.solicitar(5L, 1L, 50)).thenReturn(new OrdenReposicion("ORD-1", "ACEPTADA", 3));

        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroOrden").value("ORD-1"))
                .andExpect(jsonPath("$.estado").value("ACEPTADA"))
                .andExpect(jsonPath("$.diasEntrega").value(3));

        verify(reabastecimiento).solicitar(5L, 1L, 50);
        verifyNoMoreInteractions(reabastecimiento);
    }

    @Test
    @DisplayName("POST /api/reposiciones con cantidad no positiva devuelve 400 ProblemDetail")
    void solicitarConCantidadInvalidaDevuelve400() throws Exception {
        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":5,\"tiendaId\":1,\"cantidad\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores").isArray());

        verifyNoInteractions(reabastecimiento);
    }

    @Test
    @DisplayName("POST /api/reposiciones con producto inexistente devuelve 404 ProblemDetail")
    void solicitarProductoInexistenteDevuelve404() throws Exception {
        when(reabastecimiento.solicitar(5L, 1L, 50)).thenThrow(new RecursoNoEncontradoException("Producto", 5L));

        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    /** Imita la excepción del adaptador del proveedor sin importar la capa de adaptadores. */
    static class ServicioNoDisponibleException extends RuntimeException {
        ServicioNoDisponibleException(String mensaje) {
            super(mensaje);
        }
    }

    @Test
    @DisplayName("POST /api/reposiciones con el proveedor caído devuelve 503 ProblemDetail")
    void solicitarConProveedorCaidoDevuelve503() throws Exception {
        when(reabastecimiento.solicitar(5L, 1L, 50))
                .thenThrow(new ServicioNoDisponibleException("timeout de lectura"));

        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("timeout"))));
    }

    @Test
    @DisplayName("Un error inesperado devuelve 500 genérico sin exponer el detalle interno")
    void errorInesperadoDevuelve500Generico() throws Exception {
        when(reabastecimiento.solicitar(5L, 1L, 50))
                .thenThrow(new IllegalStateException("ORA-00942: table or view does not exist"));

        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Error interno"));
    }

    @Test
    @DisplayName("POST /api/reposiciones/recepcion devuelve 204 y delega en el caso de uso")
    void recepcionDevuelve204() throws Exception {
        mvc.perform(post("/api/reposiciones/recepcion").contentType(MediaType.APPLICATION_JSON)
                        .content(CUERPO_VALIDO))
                .andExpect(status().isNoContent());

        verify(reabastecimiento).registrarRecepcion(5L, 1L, 50);
        verifyNoMoreInteractions(reabastecimiento);
    }

    @Test
    @DisplayName("POST /recepcion sin productoId devuelve 400 ProblemDetail")
    void recepcionConCuerpoInvalidoDevuelve400() throws Exception {
        mvc.perform(post("/api/reposiciones/recepcion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tiendaId\":1,\"cantidad\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(reabastecimiento);
    }
}
