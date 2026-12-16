package com.demo.tienda.domain.service;

import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.model.Producto;
import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.CrearPedidoCommand;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Orquesta el ciclo de vida de los pedidos usando únicamente puertos de salida.
 */
public class GestionPedidosService implements GestionarPedidosUseCase {

    private final PedidoRepository pedidos;
    private final CatalogoRepository catalogo;
    private final ProcesamientoPedidoPort procesamiento;

    public GestionPedidosService(PedidoRepository pedidos,
                                 CatalogoRepository catalogo,
                                 ProcesamientoPedidoPort procesamiento) {
        this.pedidos = Objects.requireNonNull(pedidos);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.procesamiento = Objects.requireNonNull(procesamiento);
    }

    @Override
    public Pedido crear(CrearPedidoCommand comando) {
        if (comando == null || comando.lineas() == null || comando.lineas().isEmpty()) {
            throw new PedidoInvalidoException("El pedido debe tener al menos una línea");
        }
        catalogo.buscarTienda(comando.tiendaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Tienda", comando.tiendaId()));

        List<LineaPedido> lineas = new ArrayList<>();
        for (CrearPedidoCommand.LineaSolicitada solicitada : comando.lineas()) {
            Producto producto = catalogo.buscarProducto(solicitada.productoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto", solicitada.productoId()));
            if (!producto.activo()) {
                throw new PedidoInvalidoException("El producto " + producto.id() + " no está activo");
            }
            lineas.add(new LineaPedido(producto.id(), solicitada.cantidad(), producto.precio()));
        }
        return pedidos.guardar(Pedido.nuevo(comando.tiendaId(), lineas));
    }

    @Override
    public Pedido confirmar(Long pedidoId) {
        consultar(pedidoId);
        procesamiento.confirmar(pedidoId);
        return consultar(pedidoId);
    }

    @Override
    public Pedido cancelar(Long pedidoId) {
        consultar(pedidoId);
        procesamiento.cancelar(pedidoId);
        return consultar(pedidoId);
    }

    @Override
    public Pedido consultar(Long pedidoId) {
        return pedidos.buscarPorId(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", pedidoId));
    }

    @Override
    public List<Pedido> listarPorTienda(Long tiendaId) {
        return pedidos.listarPorTienda(tiendaId);
    }
}
