package com.demo.tienda.adapters.demo;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.ports.out.ProveedorPort;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Proveedor simulado en memoria para el perfil "demo", donde no hay WireMock.
 * Responde como el mock de proveedor-simulado/: orden ACEPTADA con entrega en 3 días.
 */
@Component
@Profile("demo")
public class ProveedorSimuladoAdapter implements ProveedorPort {

    private final AtomicInteger secuencia = new AtomicInteger();

    @Override
    public OrdenReposicion solicitarReposicion(String sku, int cantidad) {
        return new OrdenReposicion(String.format("ORD-%04d", secuencia.incrementAndGet()), "ACEPTADA", 3);
    }
}
