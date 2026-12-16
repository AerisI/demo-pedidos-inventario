package com.demo.tienda.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Entidad JPA de la tabla PRODUCTO. Uso interno del adaptador de persistencia. */
@Entity
@Table(name = "PRODUCTO")
class ProductoEntity {

    /** Valor de ACTIVO para productos activos. */
    static final String ACTIVO_SI = "S";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "SKU", nullable = false, length = 40)
    private String sku;

    @Column(name = "NOMBRE", nullable = false, length = 150)
    private String nombre;

    @Column(name = "PRECIO", nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    // CHAR(1) 'S'/'N'; el tipo JDBC CHAR hace coincidir la validación del esquema.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ACTIVO", nullable = false, columnDefinition = "CHAR(1)")
    private String activo;

    protected ProductoEntity() {
        // requerido por JPA
    }

    Long getId() {
        return id;
    }

    String getSku() {
        return sku;
    }

    String getNombre() {
        return nombre;
    }

    BigDecimal getPrecio() {
        return precio;
    }

    boolean estaActivo() {
        return ACTIVO_SI.equals(activo);
    }
}
