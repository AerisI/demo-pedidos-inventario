package com.demo.tienda.entrypoints.soap;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/**
 * Contrato SOAP (code-first) para consultar la disponibilidad de un producto en una tienda.
 */
@WebService(name = "DisponibilidadWs", targetNamespace = DisponibilidadWs.NAMESPACE)
public interface DisponibilidadWs {

    String NAMESPACE = "http://tienda.demo.com/disponibilidad";

    /**
     * @throws RecursoNoEncontradoFault si el producto o la tienda no existen
     */
    @WebMethod(operationName = "consultarDisponibilidad")
    @WebResult(name = "disponibilidad", targetNamespace = NAMESPACE)
    DisponibilidadResponse consultarDisponibilidad(
            @WebParam(name = "productoId", targetNamespace = NAMESPACE) Long productoId,
            @WebParam(name = "tiendaId", targetNamespace = NAMESPACE) Long tiendaId)
            throws RecursoNoEncontradoFault;
}
