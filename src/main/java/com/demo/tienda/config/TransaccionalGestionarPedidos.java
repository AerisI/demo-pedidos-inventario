package com.demo.tienda.config;

import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import java.util.List;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Decorador que ejecuta las escrituras de pedidos dentro de una transacción.
 * La transacción hace rollback ante cualquier RuntimeException, lo que deshace las
 * reservas parciales de stock si confirmar falla con StockInsuficienteException.
 */
final class TransaccionalGestionarPedidos implements GestionarPedidosUseCase {

    private final GestionarPedidosUseCase delegado;
    private final TransactionTemplate transaccion;

    TransaccionalGestionarPedidos(GestionarPedidosUseCase delegado, TransactionTemplate transaccion) {
        this.delegado = delegado;
        this.transaccion = transaccion;
    }

    @Override
    public Pedido crear(CrearPedidoCommand comando) {
        return transaccion.execute(estado -> delegado.crear(comando));
    }

    @Override
    public Pedido confirmar(Long pedidoId) {
        return transaccion.execute(estado -> delegado.confirmar(pedidoId));
    }

    @Override
    public Pedido cancelar(Long pedidoId) {
        return transaccion.execute(estado -> delegado.cancelar(pedidoId));
    }

    @Override
    public Pedido consultar(Long pedidoId) {
        return delegado.consultar(pedidoId);
    }

    @Override
    public List<Pedido> listarPorTienda(Long tiendaId) {
        return delegado.listarPorTienda(tiendaId);
    }
}
