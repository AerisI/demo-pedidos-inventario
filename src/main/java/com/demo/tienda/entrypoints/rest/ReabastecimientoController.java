package com.demo.tienda.entrypoints.rest;

import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import com.demo.tienda.entrypoints.rest.dto.OrdenReposicionResponse;
import com.demo.tienda.entrypoints.rest.dto.RecepcionRequest;
import com.demo.tienda.entrypoints.rest.dto.SolicitudReposicionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reposiciones")
@Tag(name = "Reabastecimiento", description = "Solicitud de reposición al proveedor y recepción de mercancía")
public class ReabastecimientoController {

    private final ReabastecerUseCase reabastecimiento;

    public ReabastecimientoController(ReabastecerUseCase reabastecimiento) {
        this.reabastecimiento = reabastecimiento;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Solicitar una reposición al proveedor")
    public OrdenReposicionResponse solicitar(@Valid @RequestBody SolicitudReposicionRequest solicitud) {
        return OrdenReposicionResponse.desde(
                reabastecimiento.solicitar(solicitud.productoId(), solicitud.tiendaId(), solicitud.cantidad()));
    }

    @PostMapping("/recepcion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Registrar la recepción de mercancía en una tienda")
    public void registrarRecepcion(@Valid @RequestBody RecepcionRequest solicitud) {
        reabastecimiento.registrarRecepcion(solicitud.productoId(), solicitud.tiendaId(), solicitud.cantidad());
    }
}
