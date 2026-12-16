package com.demo.tienda.entrypoints.web;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Página de inicio: pedidos por estado y alertas abiertas de una tienda.
 */
@Controller
public class ResumenWebController {

    private final GestionarPedidosUseCase pedidos;
    private final ConsultarInventarioUseCase inventario;
    private final CatalogoRepository catalogo;

    public ResumenWebController(GestionarPedidosUseCase pedidos,
                                ConsultarInventarioUseCase inventario,
                                CatalogoRepository catalogo) {
        this.pedidos = pedidos;
        this.inventario = inventario;
        this.catalogo = catalogo;
    }

    @GetMapping("/")
    public String resumen(@RequestParam(required = false) Long tiendaId, Model model) {
        List<Tienda> tiendas = catalogo.listarTiendas();
        Long activa = WebSupport.tiendaActiva(tiendaId, tiendas);

        Map<EstadoPedido, Long> porEstado = new EnumMap<>(EstadoPedido.class);
        for (EstadoPedido estado : EstadoPedido.values()) {
            porEstado.put(estado, 0L);
        }
        List<AlertaStock> alertas = List.of();
        if (activa != null) {
            for (Pedido pedido : pedidos.listarPorTienda(activa)) {
                porEstado.merge(pedido.estado(), 1L, Long::sum);
            }
            alertas = inventario.alertasAbiertas().stream()
                    .filter(a -> activa.equals(a.tiendaId()))
                    .toList();
        }

        model.addAttribute("activo", "inicio");
        model.addAttribute("tiendas", tiendas);
        model.addAttribute("tiendaId", activa);
        model.addAttribute("pedidosPorEstado", porEstado);
        model.addAttribute("totalAlertas", alertas.size());
        return "index";
    }
}
