package com.demo.tienda.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Entidad JPA de la tabla LINEA_PEDIDO. Uso interno del adaptador de persistencia. */
@Entity
@Table(name = "LINEA_PEDIDO")
class LineaPedidoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PEDIDO_ID", nullable = false)
    private PedidoEntity pedido;

    @Column(name = "PRODUCTO_ID", nullable = false)
    private Long productoId;

    @Column(name = "CANTIDAD", nullable = false)
    private int cantidad;

    @Column(name = "PRECIO_UNITARIO", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    protected LineaPedidoEntity() {
        // requerido por JPA
    }

    LineaPedidoEntity(Long productoId, int cantidad, BigDecimal precioUnitario) {
        this.productoId = productoId;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    void asignarPedido(PedidoEntity pedido) {
        this.pedido = pedido;
    }

    Long getProductoId() {
        return productoId;
    }

    int getCantidad() {
        return cantidad;
    }

    BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }
}
