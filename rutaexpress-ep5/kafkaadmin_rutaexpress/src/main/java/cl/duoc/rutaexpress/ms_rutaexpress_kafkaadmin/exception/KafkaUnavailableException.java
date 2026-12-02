package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception;

/** El clúster no respondió a tiempo (brokers caídos o inalcanzables). */
public class KafkaUnavailableException extends RuntimeException {
    public KafkaUnavailableException(String message) {
        super(message);
    }
}
