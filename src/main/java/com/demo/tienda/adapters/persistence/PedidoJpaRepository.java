package com.demo.tienda.adapters.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Repositorio Spring Data de pedidos (detalle interno del adaptador). */
interface PedidoJpaRepository extends JpaRepository<PedidoEntity, Long> {

    /** Carga el pedido con sus líneas en una sola consulta. */
    @EntityGraph(attributePaths = "lineas")
    Optional<PedidoEntity> findById(Long id);

    /** Una sola consulta (join) para pedidos y líneas: evita el problema N+1. */
    @Query("select distinct p from PedidoEntity p left join fetch p.lineas "
            + "where p.tiendaId = :tiendaId order by p.creadoEn desc, p.id desc")
    List<PedidoEntity> listarConLineasPorTienda(@Param("tiendaId") Long tiendaId);
}
