package com.demo.tienda.entrypoints.web;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Consulta de stock por tienda y solicitud de reposición al proveedor.
 */
@Controller
public class InventarioWebController {

    private final ConsultarInventarioUseCase inventario;
    private final ReabastecerUseCase reabastecimiento;
    private final CatalogoRepository catalogo;

    public InventarioWebController(ConsultarInventarioUseCase inventario,
                                   ReabastecerUseCase reabastecimiento,
                                   CatalogoRepository catalogo) {
        this.inventario = inventario;
        this.reabastecimiento = reabastecimiento;
        this.catalogo = catalogo;
    }

    /** Fila de stock preparada para la vista. */
    public record FilaInventario(Long productoId, String sku, String nombre, int cantidad, boolean bajoMinimo) {
    }

    @GetMapping("/web/inventario")
    public String ver(@RequestParam(required = false) Long tiendaId, Model model) {
        List<Tienda> tiendas = catalogo.listarTiendas();
        Long activa = WebSupport.tiendaActiva(tiendaId, tiendas);
        List<FilaInventario> filas = List.of();
        if (activa != null) {
            Map<Long, Producto> productos = catalogo.listarProductosActivos().stream()
                    .collect(Collectors.toMap(Producto::id, p -> p));
            // Disponibilidad no trae el stock mínimo, así que "bajo mínimo" se deduce
            // de las alertas abiertas de esta tienda (las genera la base de datos al cruzar el mínimo).
            Set<Long> bajoMinimo = inventario.alertasAbiertas().stream()
                    .filter(a -> activa.equals(a.tiendaId()))
                    .map(AlertaStock::productoId)
                    .collect(Collectors.toSet());
            filas = inventario.inventarioDeTienda(activa).stream()
                    .map((Disponibilidad d) -> {
                        Producto p = productos.get(d.productoId());
                        return new FilaInventario(d.productoId(),
                                p == null ? "" : p.sku(),
                                p == null ? "Producto " + d.productoId() : p.nombre(),
                                d.cantidad(),
                                bajoMinimo.contains(d.productoId()));
                    })
                    .toList();
        }
        model.addAttribute("activo", "inventario");
        model.addAttribute("tiendas", tiendas);
        model.addAttribute("tiendaId", activa);
        model.addAttribute("filas", filas);
        return "inventario";
    }

    /** Solo solicita la reposición al proveedor; no registra recepción de mercancía. */
    @PostMapping("/web/inventario/reposicion")
    public String pedirReposicion(@RequestParam Long tiendaId,
                                  @RequestParam Long productoId,
                                  @RequestParam int cantidad,
                                  RedirectAttributes flash) {
        try {
            OrdenReposicion orden = reabastecimiento.solicitar(productoId, tiendaId, cantidad);
            flash.addFlashAttribute("mensaje", "Reposición solicitada: orden " + orden.numeroOrden()
                    + " (" + orden.estado() + "), entrega estimada en " + orden.diasEntrega() + " días.");
        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", WebSupport.mensajeNegocio(e));
        }
        return "redirect:/web/inventario?tiendaId=" + tiendaId;
    }
}
