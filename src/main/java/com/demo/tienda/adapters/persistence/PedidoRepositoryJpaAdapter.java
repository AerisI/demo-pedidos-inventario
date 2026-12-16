package com.demo.tienda.adapters.persistence;

import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador: implementa el puerto {@link PedidoRepository} del dominio sobre Spring Data JPA.
 * Traduce entre el agregado {@link Pedido} y las entidades JPA, que no salen de este paquete.
 */
@Repository
@Transactional
public class PedidoRepositoryJpaAdapter implements PedidoRepository {

    private final PedidoJpaRepository repositorio;

    @PersistenceContext
    private EntityManager entityManager;

    public PedidoRepositoryJpaAdapter(PedidoJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Pedido guardar(Pedido pedido) {
        PedidoEntity entidad;
        if (pedido.id() == null) {
            entidad = PedidoMapper.aEntidadNueva(pedido);
        } else {
            entidad = repositorio.findById(pedido.id()).orElseThrow(
                    () -> new RecursoNoEncontradoException("Pedido", pedido.id()));
            PedidoMapper.actualizar(entidad, pedido);
        }
        return PedidoMapper.aDominio(repositorio.saveAndFlush(entidad));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Pedido> buscarPorId(Long id) {
        return repositorio.findById(id).map(entidad -> {
            // PL/SQL cambia estado/total por JDBC fuera de JPA: se refresca para no
            // devolver la copia obsoleta del contexto de persistencia (misma transacción).
            entityManager.refresh(entidad);
            return PedidoMapper.aDominio(entidad);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pedido> listarPorTienda(Long tiendaId) {
        return repositorio.listarConLineasPorTienda(tiendaId).stream()
                .map(PedidoMapper::aDominio)
                .toList();
    }
}
