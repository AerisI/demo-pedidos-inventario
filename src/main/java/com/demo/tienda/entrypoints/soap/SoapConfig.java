package com.demo.tienda.entrypoints.soap;

import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import jakarta.xml.ws.Endpoint;
import org.apache.cxf.Bus;
import org.apache.cxf.jaxws.EndpointImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publica los servicios SOAP en CXF. Con {@code cxf.path=/ws} el WSDL queda en
 * {@code /ws/disponibilidad?wsdl}.
 */
@Configuration
public class SoapConfig {

    @Bean
    public DisponibilidadWs disponibilidadWs(ConsultarInventarioUseCase consultarInventario) {
        return new DisponibilidadWsImpl(consultarInventario);
    }

    @Bean
    public Endpoint disponibilidadEndpoint(Bus bus, DisponibilidadWs disponibilidadWs) {
        EndpointImpl endpoint = new EndpointImpl(bus, disponibilidadWs);
        endpoint.publish("/disponibilidad");
        return endpoint;
    }
}
