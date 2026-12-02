package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception;

public class InvalidKafkaRequestException extends RuntimeException {
    public InvalidKafkaRequestException(String message) {
        super(message);
    }
}
