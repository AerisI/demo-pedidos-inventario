package com.demo.tienda.domain.model;

import java.math.BigDecimal;

/**
 * Producto del catálogo.
 */
public record Producto(Long id, String sku, String nombre, BigDecimal precio, boolean activo) {
}
