package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
