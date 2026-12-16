package com.demo.tienda.adapters.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio Spring Data de productos (detalle interno del adaptador). */
interface ProductoJpaRepository extends JpaRepository<ProductoEntity, Long> {

    List<ProductoEntity> findByActivoOrderByNombre(String activo);
}
