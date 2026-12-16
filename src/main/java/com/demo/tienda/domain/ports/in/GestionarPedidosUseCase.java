package com.demo.tienda.domain.ports.in;

import com.demo.tienda.domain.model.Pedido;
import java.util.List;

/**
 * Casos de uso del ciclo de vida de los pedidos.
 */
public interface GestionarPedidosUseCase {

    Pedido crear(CrearPedidoCommand comando);

    Pedido confirmar(Long pedidoId);

    Pedido cancelar(Long pedidoId);

    Pedido consultar(Long pedidoId);

    List<Pedido> listarPorTienda(Long tiendaId);
}
