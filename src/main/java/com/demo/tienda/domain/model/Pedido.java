package com.demo.tienda.domain.model;

import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Agregado raíz de un pedido de una tienda.
 *
 * <p>El total oficial (subtotal más impuestos) lo calcula la base de datos al
 * confirmar; por eso un pedido nuevo parte con total cero y lo recibe en
 * {@link #marcarConfirmado(BigDecimal)}.
 */
public final class Pedido {

    private final Long id;
    private final Long tiendaId;
    private final List<LineaPedido> lineas;
    private final Instant creadoEn;
    private EstadoPedido estado;
    private BigDecimal total;
    private Instant confirmadoEn;

    private Pedido(Long id, Long tiendaId, List<LineaPedido> lineas, EstadoPedido estado,
                   BigDecimal total, Instant creadoEn, Instant confirmadoEn) {
        this.id = id;
        this.tiendaId = tiendaId;
        this.lineas = lineas;
        this.estado = estado;
        this.total = total;
        this.creadoEn = creadoEn;
        this.confirmadoEn = confirmadoEn;
    }

    /** Crea un pedido nuevo en estado CREADO, validando sus líneas. */
    public static Pedido nuevo(Long tiendaId, List<LineaPedido> lineas) {
        if (tiendaId == null) {
            throw new PedidoInvalidoException("El pedido debe indicar una tienda");
        }
        if (lineas == null || lineas.isEmpty()) {
            throw new PedidoInvalidoException("El pedido debe tener al menos una línea");
        }
        lineas.forEach(linea -> {
            if (linea == null || linea.cantidad() <= 0) {
                throw new PedidoInvalidoException("Todas las líneas deben tener cantidad mayor que cero");
            }
        });
        return new Pedido(null, tiendaId, List.copyOf(lineas), EstadoPedido.CREADO,
                BigDecimal.ZERO, Instant.now(), null);
    }

    /** Reconstruye un pedido ya persistido, sin revalidar su historia. */
    public static Pedido reconstituir(Long id, Long tiendaId, List<LineaPedido> lineas,
                                      EstadoPedido estado, BigDecimal total,
                                      Instant creadoEn, Instant confirmadoEn) {
        return new Pedido(id, tiendaId, List.copyOf(lineas), estado, total, creadoEn, confirmadoEn);
    }

    public void marcarConfirmado(BigDecimal totalCalculado) {
        transicionarA(EstadoPedido.CONFIRMADO);
        this.total = totalCalculado;
        this.confirmadoEn = Instant.now();
    }

    public void marcarCancelado() {
        transicionarA(EstadoPedido.CANCELADO);
    }

    private void transicionarA(EstadoPedido destino) {
        if (!estado.puedeTransicionarA(destino)) {
            throw new TransicionInvalidaException(estado, destino);
        }
        this.estado = destino;
    }

    public Long id() {
        return id;
    }

    public Long tiendaId() {
        return tiendaId;
    }

    public List<LineaPedido> lineas() {
        return lineas;
    }

    public EstadoPedido estado() {
        return estado;
    }

    public BigDecimal total() {
        return total;
    }

    public Instant creadoEn() {
        return creadoEn;
    }

    public Instant confirmadoEn() {
        return confirmadoEn;
    }
}
