package com.demo.tienda.entrypoints.rest.dto;

import com.demo.tienda.domain.model.OrdenReposicion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Orden de reposición aceptada por el proveedor")
public record OrdenReposicionResponse(String numeroOrden, String estado, int diasEntrega) {

    public static OrdenReposicionResponse desde(OrdenReposicion o) {
        return new OrdenReposicionResponse(o.numeroOrden(), o.estado(), o.diasEntrega());
    }
}
