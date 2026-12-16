package com.demo.tienda.entrypoints.rest;

import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import com.demo.tienda.entrypoints.rest.dto.CrearPedidoRequest;
import com.demo.tienda.entrypoints.rest.dto.PedidoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos", description = "Creación, confirmación, cancelación y consulta de pedidos")
public class PedidoController {

    private final GestionarPedidosUseCase pedidos;

    public PedidoController(GestionarPedidosUseCase pedidos) {
        this.pedidos = pedidos;
    }

    @PostMapping
    @Operation(summary = "Crear un pedido", description = "Crea un pedido en estado CREADO con los precios vigentes del catálogo")
    public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody CrearPedidoRequest solicitud) {
        PedidoResponse creado = PedidoResponse.desde(pedidos.crear(solicitud.aComando()));
        return ResponseEntity.created(URI.create("/api/pedidos/" + creado.id())).body(creado);
    }

    @PostMapping("/{id}/confirmar")
    @Operation(summary = "Confirmar un pedido", description = "Descuenta el stock y calcula el total con impuestos")
    public PedidoResponse confirmar(@PathVariable Long id) {
        return PedidoResponse.desde(pedidos.confirmar(id));
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar un pedido", description = "Cancela el pedido y devuelve el stock si estaba confirmado")
    public PedidoResponse cancelar(@PathVariable Long id) {
        return PedidoResponse.desde(pedidos.cancelar(id));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un pedido por identificador")
    public PedidoResponse consultar(@PathVariable Long id) {
        return PedidoResponse.desde(pedidos.consultar(id));
    }

    @GetMapping
    @Operation(summary = "Listar los pedidos de una tienda")
    public List<PedidoResponse> listarPorTienda(@RequestParam Long tiendaId) {
        return pedidos.listarPorTienda(tiendaId).stream().map(PedidoResponse::desde).toList();
    }
}
