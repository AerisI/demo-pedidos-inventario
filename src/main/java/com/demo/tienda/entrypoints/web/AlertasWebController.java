package com.demo.tienda.entrypoints.web;

import com.demo.tienda.domain.model.AlertaStock;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.Tienda;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Listado de alertas de stock abiertas de todas las tiendas.
 */
@Controller
public class AlertasWebController {

    private final ConsultarInventarioUseCase inventario;
    private final CatalogoRepository catalogo;

    public AlertasWebController(ConsultarInventarioUseCase inventario, CatalogoRepository catalogo) {
        this.inventario = inventario;
        this.catalogo = catalogo;
    }

    /** Fila de alerta preparada para la vista. */
    public record AlertaVista(String tienda, String producto, int cantidadActual, int stockMinimo, String creada) {
    }

    @GetMapping("/web/alertas")
    public String listar(Model model) {
        Map<Long, String> tiendas = catalogo.listarTiendas().stream()
                .collect(Collectors.toMap(Tienda::id, Tienda::nombre));
        Map<Long, String> productos = catalogo.listarProductosActivos().stream()
                .collect(Collectors.toMap(Producto::id, Producto::nombre));
        List<AlertaVista> filas = inventario.alertasAbiertas().stream()
                .map((AlertaStock a) -> new AlertaVista(
                        tiendas.getOrDefault(a.tiendaId(), "Tienda " + a.tiendaId()),
                        productos.getOrDefault(a.productoId(), "Producto " + a.productoId()),
                        a.cantidadActual(), a.stockMinimo(), WebSupport.fecha(a.creadaEn())))
                .toList();
        model.addAttribute("activo", "alertas");
        model.addAttribute("alertas", filas);
        return "alertas";
    }
}
