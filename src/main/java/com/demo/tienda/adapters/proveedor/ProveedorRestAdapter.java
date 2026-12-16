package com.demo.tienda.adapters.proveedor;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.ports.out.ProveedorPort;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adaptador del puerto {@link ProveedorPort} sobre la API REST del proveedor.
 *
 * <p>Traduce la llamada de dominio a {@code POST /api/reposiciones} y la respuesta JSON al
 * record {@link OrdenReposicion}. Los errores HTTP y de red se convierten en
 * {@link ProveedorNoDisponibleException}.
 */
@Component
@Profile("!demo")
public class ProveedorRestAdapter implements ProveedorPort {

    private static final Duration TIMEOUT_CONEXION = Duration.ofSeconds(2);
    private static final Duration TIMEOUT_LECTURA = Duration.ofSeconds(5);
    private static final String RUTA_REPOSICIONES = "/api/reposiciones";

    private final RestClient restClient;

    @Autowired
    public ProveedorRestAdapter(@Value("${proveedor.base-url}") String baseUrl) {
        this(construirRestClient(baseUrl));
    }

    ProveedorRestAdapter(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public OrdenReposicion solicitarReposicion(String sku, int cantidad) {
        RespuestaReposicionDto respuesta;
        try {
            respuesta = restClient.post()
                    .uri(RUTA_REPOSICIONES)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(new SolicitudReposicionDto(sku, cantidad))
                    .retrieve()
                    .body(RespuestaReposicionDto.class);
        } catch (RestClientException e) {
            // Cubre errores 4xx/5xx, fallos de red, timeouts y respuestas ilegibles.
            throw new ProveedorNoDisponibleException(
                    "No se pudo solicitar la reposición del SKU " + sku + " al proveedor", e);
        }
        return aOrdenReposicion(sku, respuesta);
    }

    private static OrdenReposicion aOrdenReposicion(String sku, RespuestaReposicionDto respuesta) {
        if (respuesta == null || respuesta.numeroOrden() == null
                || respuesta.estado() == null || respuesta.diasEntrega() == null) {
            throw new ProveedorNoDisponibleException(
                    "Respuesta incompleta del proveedor para el SKU " + sku);
        }
        return new OrdenReposicion(respuesta.numeroOrden(), respuesta.estado(), respuesta.diasEntrega());
    }

    private static RestClient construirRestClient(String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TIMEOUT_CONEXION)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        fabrica.setReadTimeout(TIMEOUT_LECTURA);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(fabrica)
                .build();
    }
}
