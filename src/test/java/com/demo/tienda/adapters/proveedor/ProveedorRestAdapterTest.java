package com.demo.tienda.adapters.proveedor;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("ProveedorRestAdapter")
class ProveedorRestAdapterTest {

    private static final String RUTA = "/api/reposiciones";
    private static final String RESPUESTA_OK =
            "{\"numeroOrden\":\"OC-1001\",\"estado\":\"ACEPTADA\",\"diasEntrega\":3}";

    private WireMockServer servidor;
    private ProveedorRestAdapter adaptador;

    @BeforeEach
    void iniciarServidor() {
        servidor = new WireMockServer(options().dynamicPort());
        servidor.start();
        adaptador = new ProveedorRestAdapter(servidor.baseUrl());
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop();
    }

    @Test
    @DisplayName("una respuesta 201 se mapea a OrdenReposicion")
    void respuesta201SeMapeaAOrdenReposicion() {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse()
                .withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody(RESPUESTA_OK)));

        OrdenReposicion orden = adaptador.solicitarReposicion("SKU-0001", 25);

        assertThat(orden).isEqualTo(new OrdenReposicion("OC-1001", "ACEPTADA", 3));
    }

    @Test
    @DisplayName("la petición es un POST JSON con el sku y la cantidad indicados")
    void laPeticionContieneSkuYCantidadCorrectos() {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse()
                .withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody(RESPUESTA_OK)));

        adaptador.solicitarReposicion("SKU-0042", 7);

        servidor.verify(1, postRequestedFor(urlEqualTo(RUTA))
                .withHeader("Content-Type", com.github.tomakehurst.wiremock.client.WireMock
                        .containing("application/json"))
                .withRequestBody(equalToJson("{\"sku\":\"SKU-0042\",\"cantidad\":7}", true, false)));
    }

    @Test
    @DisplayName("una respuesta con campos desconocidos se acepta ignorándolos")
    void ignoraCamposDesconocidosEnLaRespuesta() {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"numeroOrden\":\"OC-7\",\"estado\":\"ACEPTADA\",\"diasEntrega\":1,"
                        + "\"extra\":\"x\"}")));

        assertThat(adaptador.solicitarReposicion("SKU-0001", 1))
                .isEqualTo(new OrdenReposicion("OC-7", "ACEPTADA", 1));
    }

    @ParameterizedTest(name = "HTTP {0} se traduce a ProveedorNoDisponibleException")
    @ValueSource(ints = {400, 404, 500, 503})
    @DisplayName("los errores HTTP se traducen a ProveedorNoDisponibleException")
    void erroresHttpSeTraducen(int estado) {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse().withStatus(estado)));

        assertThatThrownBy(() -> adaptador.solicitarReposicion("SKU-0001", 5))
                .isInstanceOf(ProveedorNoDisponibleException.class)
                .hasCauseInstanceOf(org.springframework.web.client.RestClientException.class);
    }

    @Test
    @DisplayName("un timeout de lectura se traduce a ProveedorNoDisponibleException")
    void timeoutDeLecturaSeTraduce() {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse()
                .withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody(RESPUESTA_OK)
                .withFixedDelay(6500)));

        assertThatThrownBy(() -> adaptador.solicitarReposicion("SKU-0001", 5))
                .isInstanceOf(ProveedorNoDisponibleException.class)
                .hasCauseInstanceOf(org.springframework.web.client.RestClientException.class);
    }

    @Test
    @DisplayName("una respuesta con campos faltantes se traduce a ProveedorNoDisponibleException")
    void respuestaIncompletaSeTraduce() {
        servidor.stubFor(post(urlEqualTo(RUTA)).willReturn(aResponse()
                .withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"numeroOrden\":\"OC-9\"}")));

        assertThatThrownBy(() -> adaptador.solicitarReposicion("SKU-0001", 5))
                .isInstanceOf(ProveedorNoDisponibleException.class);
    }

    @Test
    @DisplayName("una conexión rechazada se traduce a ProveedorNoDisponibleException")
    void conexionRechazadaSeTraduce() {
        servidor.stop();

        assertThatThrownBy(() -> adaptador.solicitarReposicion("SKU-0001", 5))
                .isInstanceOf(ProveedorNoDisponibleException.class);
    }
}
