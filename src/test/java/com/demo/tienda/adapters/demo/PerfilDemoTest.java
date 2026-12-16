package com.demo.tienda.adapters.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Arranca la aplicación completa con el perfil "demo" (H2 en memoria, sin Oracle ni Docker) y
 * recorre por la API REST las mismas reglas que cubren los paquetes PL/SQL en Oracle.
 * Cada prueba usa un producto distinto para no depender del orden de ejecución.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@DisplayName("Perfil demo (H2)")
class PerfilDemoTest {

    private static final long TIENDA = 1;

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("confirmar descuenta stock y calcula el total con IVA; cancelar lo devuelve")
    void confirmarYCancelar() throws Exception {
        long producto = 2;
        int antes = disponible(producto);
        long id = crearPedido(producto, 3);

        // 3 x 6200 = 18600; con IVA del 19 % = 22134.00
        mvc.perform(post("/api/pedidos/{id}/confirmar", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"))
                .andExpect(jsonPath("$.total").value(22134.0));
        assertDisponible(producto, antes - 3);

        mvc.perform(post("/api/pedidos/{id}/confirmar", id)).andExpect(status().isConflict());

        mvc.perform(post("/api/pedidos/{id}/cancelar", id)).andExpect(status().isOk());
        assertDisponible(producto, antes);
        mvc.perform(post("/api/pedidos/{id}/cancelar", id)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("sin stock suficiente responde 409 y no cambia nada")
    void sinStock() throws Exception {
        long producto = 3;
        int antes = disponible(producto);
        long id = crearPedido(producto, antes + 1);

        mvc.perform(post("/api/pedidos/{id}/confirmar", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("disponible " + antes)));
        assertDisponible(producto, antes);
        mvc.perform(get("/api/pedidos/{id}", id)).andExpect(jsonPath("$.estado").value("CREADO"));
    }

    @Test
    @DisplayName("bajar del mínimo crea una alerta y la recepción la cierra")
    void alertaYRecepcion() throws Exception {
        long producto = 4;
        int antes = disponible(producto);
        long id = crearPedido(producto, antes - 5); // quedan 5, por debajo del mínimo de 10
        mvc.perform(post("/api/pedidos/{id}/confirmar", id)).andExpect(status().isOk());

        String filtro = "$[?(@.productoId == " + producto + " && @.tiendaId == " + TIENDA + ")]";
        mvc.perform(get("/api/inventario/alertas"))
                .andExpect(jsonPath(filtro + ".cantidadActual").value(org.hamcrest.Matchers.contains(5)));

        mvc.perform(post("/api/reposiciones/recepcion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":" + producto + ",\"tiendaId\":" + TIENDA + ",\"cantidad\":30}"))
                .andExpect(status().isNoContent());
        assertDisponible(producto, 35);
        mvc.perform(get("/api/inventario/alertas"))
                .andExpect(jsonPath(filtro).isEmpty());
    }

    @Test
    @DisplayName("la reposición al proveedor usa el proveedor simulado")
    void reposicionSimulada() throws Exception {
        mvc.perform(post("/api/reposiciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":1,\"tiendaId\":1,\"cantidad\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACEPTADA"));
    }

    private long crearPedido(long producto, int cantidad) throws Exception {
        String cuerpo = mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tiendaId\":" + TIENDA + ",\"lineas\":[{\"productoId\":" + producto
                                + ",\"cantidad\":" + cantidad + "}]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    private int disponible(long producto) throws Exception {
        String cuerpo = mvc.perform(get("/api/inventario/disponibilidad")
                        .param("productoId", String.valueOf(producto)).param("tiendaId", String.valueOf(TIENDA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.cantidad");
    }

    private void assertDisponible(long producto, int esperado) throws Exception {
        mvc.perform(get("/api/inventario/disponibilidad")
                        .param("productoId", String.valueOf(producto)).param("tiendaId", String.valueOf(TIENDA)))
                .andExpect(jsonPath("$.cantidad").value(esperado));
    }
}
