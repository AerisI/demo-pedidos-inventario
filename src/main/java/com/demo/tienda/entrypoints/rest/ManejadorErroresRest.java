package com.demo.tienda.entrypoints.rest;

import com.demo.tienda.domain.model.excepcion.PedidoInvalidoException;
import com.demo.tienda.domain.model.excepcion.RecursoNoEncontradoException;
import com.demo.tienda.domain.model.excepcion.StockInsuficienteException;
import com.demo.tienda.domain.model.excepcion.TransicionInvalidaException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduce las excepciones de dominio y de infraestructura a respuestas ProblemDetail (RFC 9457).
 */
@RestControllerAdvice
public class ManejadorErroresRest {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErroresRest.class);
    private static final String SUFIJO_NO_DISPONIBLE = "NoDisponibleException";

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler({PedidoInvalidoException.class, IllegalArgumentException.class})
    public ProblemDetail solicitudInvalida(RuntimeException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacion(MethodArgumentNotValidException ex) {
        List<String> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .toList();
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "Hay errores de validación en la solicitud");
        problema.setProperty("errores", errores);
        return problema;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ProblemDetail parametrosIncorrectos(Exception ex) {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El cuerpo o los parámetros de la solicitud son incorrectos");
    }

    @ExceptionHandler({StockInsuficienteException.class, TransicionInvalidaException.class})
    public ProblemDetail conflicto(RuntimeException ex) {
        return problema(HttpStatus.CONFLICT, "Conflicto con el estado actual", ex.getMessage());
    }

    /**
     * Captura el resto de errores: los del tipo "...NoDisponibleException" (servicio externo caído)
     * se informan como 503; cualquier otro como 500 genérico sin exponer detalles.
     */
    @ExceptionHandler(RuntimeException.class)
    public ProblemDetail inesperado(RuntimeException ex) {
        if (ex.getClass().getSimpleName().endsWith(SUFIJO_NO_DISPONIBLE)) {
            LOG.warn("Servicio externo no disponible: {}", ex.getMessage());
            return problema(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible",
                    "Un servicio externo no está disponible; inténtelo más tarde");
        }
        LOG.error("Error interno no controlado", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "Error interno");
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
