package com.demo.tienda.domain.ports.out;

import com.demo.tienda.domain.model.Pedido;
import java.util.List;
import java.util.Optional;

/**
 * Persistencia del agregado {@link Pedido}.
 */
public interface PedidoRepository {

    /** Guarda el pedido (alta o actualización) y devuelve la versión persistida con su id. */
    Pedido guardar(Pedido pedido);

    Optional<Pedido> buscarPorId(Long id);

    List<Pedido> listarPorTienda(Long tiendaId);
}
