package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

/** Cambios de configuración de un tópico. Un valor nulo o vacío restablece el valor por defecto de esa clave. */
public record TopicConfigUpdateDTO(@NotEmpty Map<String, String> configs) {
}
