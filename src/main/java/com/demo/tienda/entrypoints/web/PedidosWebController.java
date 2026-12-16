package com.demo.tienda.entrypoints.web;

import com.demo.tienda.domain.model.EstadoPedido;
import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand.LineaSolicitada;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Listado, creación, confirmación y cancelación de pedidos desde la web.
 */
@Controller
public class PedidosWebController {

    private final GestionarPedidosUseCase pedidos;
    private final CatalogoRepository catalogo;

    public PedidosWebController(GestionarPedidosUseCase pedidos, CatalogoRepository catalogo) {
        this.pedidos = pedidos;
        this.catalogo = catalogo;
    }

    /** Fila de pedido preparada para la vista. */
    public record PedidoVista(Long id, String estado, boolean puedeConfirmar, boolean puedeCancelar,
                              String total, String creado, String lineas) {
    }

    @GetMapping("/web/pedidos")
    public String listar(@RequestParam(required = false) Long tiendaId, Model model) {
        List<Tienda> tiendas = catalogo.listarTiendas();
        Long activa = WebSupport.tiendaActiva(tiendaId, tiendas);
        List<Producto> productos = catalogo.listarProductosActivos();
        Map<Long, String> nombres = productos.stream()
                .collect(Collectors.toMap(Producto::id, Producto::nombre));

        List<PedidoVista> filas = activa == null ? List.of()
                : pedidos.listarPorTienda(activa).stream().map(p -> aVista(p, nombres)).toList();

        model.addAttribute("activo", "pedidos");
        model.addAttribute("tiendas", tiendas);
        model.addAttribute("tiendaId", activa);
        model.addAttribute("productos", productos);
        model.addAttribute("pedidos", filas);
        return "pedidos";
    }

    @PostMapping("/web/pedidos")
    public String crear(@RequestParam Long tiendaId,
                        @RequestParam(name = "productoId", required = false) List<Long> productoIds,
                        @RequestParam(name = "cantidad", required = false) List<Integer> cantidades,
                        RedirectAttributes flash) {
        List<LineaSolicitada> lineas = new ArrayList<>();
        if (productoIds != null && cantidades != null) {
            for (int i = 0; i < Math.min(productoIds.size(), cantidades.size()); i++) {
                Integer cantidad = cantidades.get(i);
                if (cantidad != null && cantidad != 0) {
                    lineas.add(new LineaSolicitada(productoIds.get(i), cantidad));
                }
            }
        }
        ejecutar(flash, () -> {
            Pedido creado = pedidos.crear(new CrearPedidoCommand(tiendaId, lineas));
            return "Pedido #" + creado.id() + " creado. Ya puede confirmarlo.";
        });
        return volver(tiendaId);
    }

    @PostMapping("/web/pedidos/{id}/confirmar")
    public String confirmar(@PathVariable Long id, @RequestParam Long tiendaId, RedirectAttributes flash) {
        ejecutar(flash, () -> {
            Pedido p = pedidos.confirmar(id);
            return "Pedido #" + p.id() + " confirmado. El inventario se ha actualizado.";
        });
        return volver(tiendaId);
    }

    @PostMapping("/web/pedidos/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @RequestParam Long tiendaId, RedirectAttributes flash) {
        ejecutar(flash, () -> {
            Pedido p = pedidos.cancelar(id);
            return "Pedido #" + p.id() + " cancelado.";
        });
        return volver(tiendaId);
    }

    private static void ejecutar(RedirectAttributes flash, java.util.function.Supplier<String> accion) {
        try {
            flash.addFlashAttribute("mensaje", accion.get());
        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", WebSupport.mensajeNegocio(e));
        }
    }

    private static String volver(Long tiendaId) {
        return "redirect:/web/pedidos?tiendaId=" + tiendaId;
    }

    private static PedidoVista aVista(Pedido p, Map<Long, String> nombres) {
        String lineas = p.lineas().stream()
                .map((LineaPedido l) -> nombres.getOrDefault(l.productoId(), "Producto " + l.productoId())
                        + " x" + l.cantidad())
                .collect(Collectors.joining(", "));
        BigDecimal total = p.total() == null ? BigDecimal.ZERO : p.total();
        return new PedidoVista(
                p.id(),
                p.estado().name(),
                p.estado().puedeTransicionarA(EstadoPedido.CONFIRMADO),
                p.estado().puedeTransicionarA(EstadoPedido.CANCELADO),
                p.estado() == EstadoPedido.CREADO ? "-" : total.toPlainString(),
                WebSupport.fecha(p.creadoEn()),
                lineas);
    }
}
