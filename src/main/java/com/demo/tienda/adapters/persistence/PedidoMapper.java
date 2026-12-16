package com.demo.tienda.adapters.persistence;

import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Traduce entre {@link PedidoEntity} y el agregado de dominio {@link Pedido}. */
final class PedidoMapper {

    private PedidoMapper() {
    }

    static Pedido aDominio(PedidoEntity entidad) {
        List<LineaPedido> lineas = entidad.getLineas().stream()
                .map(l -> new LineaPedido(l.getProductoId(), l.getCantidad(), l.getPrecioUnitario()))
                .toList();
        return Pedido.reconstituir(entidad.getId(), entidad.getTiendaId(), lineas,
                entidad.getEstado(), entidad.getTotal(),
                aInstant(entidad.getCreadoEn()), aInstant(entidad.getConfirmadoEn()));
    }

    /** Crea la entidad de un pedido nuevo (con líneas en cascada). */
    static PedidoEntity aEntidadNueva(Pedido pedido) {
        PedidoEntity entidad = new PedidoEntity(pedido.tiendaId(), pedido.estado(), pedido.total(),
                aFechaHora(pedido.creadoEn()), aFechaHora(pedido.confirmadoEn()));
        pedido.lineas().forEach(l -> entidad.agregarLinea(
                new LineaPedidoEntity(l.productoId(), l.cantidad(), l.precioUnitario())));
        return entidad;
    }

    /** Vuelca sobre una entidad existente los datos mutables del dominio. */
    static void actualizar(PedidoEntity entidad, Pedido pedido) {
        entidad.actualizarCabecera(pedido.estado(), pedido.total(), aFechaHora(pedido.confirmadoEn()));
    }

    private static Instant aInstant(LocalDateTime fechaHora) {
        return fechaHora == null ? null : fechaHora.toInstant(ZoneOffset.UTC);
    }

    private static LocalDateTime aFechaHora(Instant instante) {
        return instante == null ? null : LocalDateTime.ofInstant(instante, ZoneOffset.UTC);
    }
}
