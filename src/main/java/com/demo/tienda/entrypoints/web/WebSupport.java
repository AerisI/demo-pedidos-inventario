package com.demo.tienda.entrypoints.web;

import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.model.excepcion.DominioException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Utilidades de presentación compartidas por los controladores web.
 * No contiene reglas de negocio.
 */
final class WebSupport {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private WebSupport() {
    }

    /** Tienda a mostrar: la indicada si existe en la lista, o la primera. */
    static Long tiendaActiva(Long tiendaId, List<Tienda> tiendas) {
        if (tiendas.isEmpty()) {
            return null;
        }
        return tiendas.stream()
                .map(Tienda::id)
                .filter(id -> id.equals(tiendaId))
                .findFirst()
                .orElse(tiendas.get(0).id());
    }

    static String fecha(Instant instante) {
        return instante == null ? "" : FORMATO_FECHA.format(instante);
    }

    /** Mensaje apto para el usuario a partir de una excepción de negocio. */
    static String mensajeNegocio(RuntimeException e) {
        if (e instanceof DominioException || e instanceof IllegalArgumentException) {
            return e.getMessage();
        }
        return "No se pudo completar la operación. Inténtelo de nuevo más tarde.";
    }
}
