package com.demo.tienda.adapters.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio Spring Data de tiendas (detalle interno del adaptador). */
interface TiendaJpaRepository extends JpaRepository<TiendaEntity, Long> {

    List<TiendaEntity> findAllByOrderByNombre();
}
