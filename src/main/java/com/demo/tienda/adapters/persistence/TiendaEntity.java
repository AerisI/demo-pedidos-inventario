package com.demo.tienda.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entidad JPA de la tabla TIENDA. Uso interno del adaptador de persistencia. */
@Entity
@Table(name = "TIENDA")
class TiendaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NOMBRE", nullable = false, length = 100)
    private String nombre;

    @Column(name = "CIUDAD", nullable = false, length = 100)
    private String ciudad;

    protected TiendaEntity() {
        // requerido por JPA
    }

    Long getId() {
        return id;
    }

    String getNombre() {
        return nombre;
    }

    String getCiudad() {
        return ciudad;
    }
}
