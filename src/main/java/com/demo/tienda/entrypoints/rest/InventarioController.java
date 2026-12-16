package com.demo.tienda.entrypoints.rest;

import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.entrypoints.rest.dto.AlertaStockResponse;
import com.demo.tienda.entrypoints.rest.dto.DisponibilidadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventario")
@Tag(name = "Inventario", description = "Consulta de existencias y alertas de stock")
public class InventarioController {

    private final ConsultarInventarioUseCase inventario;

    public InventarioController(ConsultarInventarioUseCase inventario) {
        this.inventario = inventario;
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Consultar la disponibilidad de un producto en una tienda")
    public DisponibilidadResponse disponibilidad(@RequestParam Long productoId, @RequestParam Long tiendaId) {
        return DisponibilidadResponse.desde(inventario.disponibilidad(productoId, tiendaId));
    }

    @GetMapping
    @Operation(summary = "Consultar el inventario completo de una tienda")
    public List<DisponibilidadResponse> inventarioDeTienda(@RequestParam Long tiendaId) {
        return inventario.inventarioDeTienda(tiendaId).stream().map(DisponibilidadResponse::desde).toList();
    }

    @GetMapping("/alertas")
    @Operation(summary = "Listar las alertas de stock bajo abiertas")
    public List<AlertaStockResponse> alertas() {
        return inventario.alertasAbiertas().stream().map(AlertaStockResponse::desde).toList();
    }
}
