package com.demo.tienda.entrypoints.soap;

import com.demo.tienda.domain.model.Disponibilidad;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import jakarta.jws.WebService;

/**
 * Implementación del servicio SOAP: solo traduce y delega en el puerto primario.
 */
@WebService(endpointInterface = "com.demo.tienda.entrypoints.soap.DisponibilidadWs",
        serviceName = "DisponibilidadService", portName = "DisponibilidadPort",
        targetNamespace = DisponibilidadWs.NAMESPACE)
public class DisponibilidadWsImpl implements DisponibilidadWs {

    private final ConsultarInventarioUseCase consultarInventario;

    public DisponibilidadWsImpl(ConsultarInventarioUseCase consultarInventario) {
        this.consultarInventario = consultarInventario;
    }

    @Override
    public DisponibilidadResponse consultarDisponibilidad(Long productoId, Long tiendaId)
            throws RecursoNoEncontradoFault {
        try {
            Disponibilidad d = consultarInventario.disponibilidad(productoId, tiendaId);
            return new DisponibilidadResponse(d.productoId(), d.tiendaId(), d.cantidad(), d.cantidad() > 0);
        } catch (RecursoNoEncontradoException e) {
            throw new RecursoNoEncontradoFault(e.getMessage(), e);
        }
    }
}
