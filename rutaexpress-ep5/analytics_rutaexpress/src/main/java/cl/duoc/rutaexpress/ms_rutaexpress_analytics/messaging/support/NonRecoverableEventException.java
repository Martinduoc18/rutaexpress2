package cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.support;

/** Error que no se arregla reintentando (payload inválido): el registro va directo a la DLT. */
public class NonRecoverableEventException extends RuntimeException {
    public NonRecoverableEventException(String message) {
        super(message);
    }
}
