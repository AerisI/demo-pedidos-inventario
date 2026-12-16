package com.demo.tienda.adapters.persistence;

import com.demo.tienda.domain.model.EstadoPedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad JPA de la tabla PEDIDO, con sus líneas en cascada.
 * Uso interno del adaptador de persistencia; nunca sale de este paquete.
 */
@Entity
@Table(name = "PEDIDO")
class PedidoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "TIENDA_ID", nullable = false)
    private Long tiendaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESTADO", nullable = false, length = 12)
    private EstadoPedido estado;

    @Column(name = "TOTAL", nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    // TIMESTAMP sin zona: se guarda siempre en UTC (ver PedidoMapper).
    @Column(name = "CREADO_EN", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "CONFIRMADO_EN")
    private LocalDateTime confirmadoEn;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<LineaPedidoEntity> lineas = new ArrayList<>();

    protected PedidoEntity() {
        // requerido por JPA
    }

    PedidoEntity(Long tiendaId, EstadoPedido estado, BigDecimal total,
                 LocalDateTime creadoEn, LocalDateTime confirmadoEn) {
        this.tiendaId = tiendaId;
        this.estado = estado;
        this.total = total;
        this.creadoEn = creadoEn;
        this.confirmadoEn = confirmadoEn;
    }

    /** Agrega una línea manteniendo coherente la relación bidireccional. */
    void agregarLinea(LineaPedidoEntity linea) {
        linea.asignarPedido(this);
        lineas.add(linea);
    }

    /** Actualiza los datos mutables del pedido (las líneas son inmutables una vez creadas). */
    void actualizarCabecera(EstadoPedido estado, BigDecimal total, LocalDateTime confirmadoEn) {
        this.estado = estado;
        this.total = total;
        this.confirmadoEn = confirmadoEn;
    }

    Long getId() {
        return id;
    }

    Long getTiendaId() {
        return tiendaId;
    }

    EstadoPedido getEstado() {
        return estado;
    }

    BigDecimal getTotal() {
        return total;
    }

    LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    LocalDateTime getConfirmadoEn() {
        return confirmadoEn;
    }

    List<LineaPedidoEntity> getLineas() {
        return lineas;
    }
}
