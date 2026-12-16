package com.demo.tienda.adapters.proveedor;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Respuesta del proveedor a una solicitud de reposición. Privado del paquete. */
@JsonIgnoreProperties(ignoreUnknown = true)
record RespuestaReposicionDto(String numeroOrden, String estado, Integer diasEntrega) {
}
