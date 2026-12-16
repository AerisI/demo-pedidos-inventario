package com.demo.tienda.entrypoints.soap;

import jakarta.xml.ws.WebFault;

/**
 * SOAP Fault tipado que expone al cliente el error de dominio "recurso no encontrado".
 */
@WebFault(name = "RecursoNoEncontrado", targetNamespace = DisponibilidadWs.NAMESPACE)
public class RecursoNoEncontradoFault extends Exception {

    public RecursoNoEncontradoFault(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
