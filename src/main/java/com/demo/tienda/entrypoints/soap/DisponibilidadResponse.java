package com.demo.tienda.entrypoints.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/**
 * Respuesta SOAP de la consulta de disponibilidad. Es una clase (no un record) porque JAXB
 * necesita constructor vacío y acceso por propiedades.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "DisponibilidadResponse", namespace = DisponibilidadWs.NAMESPACE,
        propOrder = {"productoId", "tiendaId", "cantidad", "disponible"})
public class DisponibilidadResponse {

    private Long productoId;
    private Long tiendaId;
    private int cantidad;
    private boolean disponible;

    public DisponibilidadResponse() {
    }

    public DisponibilidadResponse(Long productoId, Long tiendaId, int cantidad, boolean disponible) {
        this.productoId = productoId;
        this.tiendaId = tiendaId;
        this.cantidad = cantidad;
        this.disponible = disponible;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Long getTiendaId() {
        return tiendaId;
    }

    public void setTiendaId(Long tiendaId) {
        this.tiendaId = tiendaId;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }
}
