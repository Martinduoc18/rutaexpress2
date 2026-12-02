package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Nuevo total de particiones (Kafka solo permite aumentar). */
public record PartitionsUpdateDTO(@Min(2) @Max(100) int totalPartitions) {
}
