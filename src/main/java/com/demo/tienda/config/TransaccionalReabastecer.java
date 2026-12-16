package com.demo.tienda.config;

import com.demo.tienda.domain.model.OrdenReposicion;
import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Decorador que ejecuta las operaciones de reabastecimiento dentro de una transacción.
 * La transacción hace rollback ante cualquier RuntimeException, sin dejar escrituras parciales.
 */
final class TransaccionalReabastecer implements ReabastecerUseCase {

    private final ReabastecerUseCase delegado;
    private final TransactionTemplate transaccion;

    TransaccionalReabastecer(ReabastecerUseCase delegado, TransactionTemplate transaccion) {
        this.delegado = delegado;
        this.transaccion = transaccion;
    }

    @Override
    public OrdenReposicion solicitar(Long productoId, Long tiendaId, int cantidad) {
        return transaccion.execute(estado -> delegado.solicitar(productoId, tiendaId, cantidad));
    }

    @Override
    public void registrarRecepcion(Long productoId, Long tiendaId, int cantidad) {
        transaccion.executeWithoutResult(estado -> delegado.registrarRecepcion(productoId, tiendaId, cantidad));
    }
}
