package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** Solicitud de creación de un tópico. configs admite retention.ms, cleanup.policy, min.insync.replicas, etc. */
public record TopicRequestDTO(
        @NotBlank @Size(max = 249)
        @Pattern(regexp = "[a-zA-Z0-9._-]+", message = "solo letras, números, '.', '_' y '-'")
        String name,
        @Min(1) @Max(100) int partitions,
        @Min(1) @Max(10) int replicationFactor,
        Map<String, String> configs) {
}
