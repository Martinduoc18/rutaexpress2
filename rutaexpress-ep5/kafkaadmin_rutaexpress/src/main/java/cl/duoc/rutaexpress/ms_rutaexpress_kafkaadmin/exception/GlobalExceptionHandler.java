package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception;

import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.ErrorResponseDTO;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.apache.kafka.common.errors.GroupNotEmptyException;
import org.apache.kafka.common.errors.InvalidConfigurationException;
import org.apache.kafka.common.errors.InvalidPartitionsException;
import org.apache.kafka.common.errors.InvalidReplicationFactorException;
import org.apache.kafka.common.errors.InvalidRequestException;
import org.apache.kafka.common.errors.InvalidTopicException;
import org.apache.kafka.common.errors.TimeoutException;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Parámetros inválidos", details);
    }

    @ExceptionHandler(InvalidKafkaRequestException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalid(InvalidKafkaRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
    }

    @ExceptionHandler({ResourceNotFoundException.class, UnknownTopicOrPartitionException.class,
            GroupIdNotFoundException.class})
    public ResponseEntity<ErrorResponseDTO> handleNotFound(RuntimeException ex) {
        return build(HttpStatus.NOT_FOUND, "Recurso no encontrado: " + ex.getMessage(), List.of());
    }

    @ExceptionHandler({TopicExistsException.class, GroupNotEmptyException.class})
    public ResponseEntity<ErrorResponseDTO> handleConflict(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, "Conflicto: " + ex.getMessage(), List.of());
    }

    // Ej.: replicationFactor mayor que la cantidad de brokers vivos, config inexistente, partitions <= actuales
    @ExceptionHandler({InvalidReplicationFactorException.class, InvalidPartitionsException.class,
            InvalidConfigurationException.class, InvalidTopicException.class, InvalidRequestException.class})
    public ResponseEntity<ErrorResponseDTO> handleInvalidKafka(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, "Kafka rechazó la operación: " + ex.getMessage(), List.of());
    }

    @ExceptionHandler({KafkaUnavailableException.class, TimeoutException.class})
    public ResponseEntity<ErrorResponseDTO> handleUnavailable(RuntimeException ex) {
        log.error("Kafka no disponible: {}", ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Kafka no está disponible", List.of());
    }

    @ExceptionHandler(KafkaException.class)
    public ResponseEntity<ErrorResponseDTO> handleKafka(KafkaException ex) {
        log.error("Error de Kafka: {}", ex.getMessage());
        return build(HttpStatus.BAD_GATEWAY, "Error al comunicarse con Kafka", List.of());
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String message, List<String> details) {
        List<String> all = details.isEmpty() ? List.of(message) : details;
        return ResponseEntity.status(status)
                .body(new ErrorResponseDTO(Instant.now(), status.value(), message, all));
    }
}
