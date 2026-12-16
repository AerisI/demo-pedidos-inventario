package com.demo.tienda.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metadatos de la documentación OpenAPI del demo. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tiendaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Demo Tienda - API")
                .description("Demo de arquitectura hexagonal con Spring Boot, Oracle y PL/SQL: "
                        + "pedidos, inventario y reabastecimiento de una cadena de tiendas.")
                .version("1.0.0"));
    }
}
