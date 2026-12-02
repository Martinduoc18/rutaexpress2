package cl.duoc.rutaexpress.bff.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Resumen de analítica calculado por ms-rutaexpress-analytics a partir de los eventos Kafka. */
public record AnalyticsSummaryDTO(
        long shipmentEventsProcessed,
        long shipmentsCreated,
        Map<String, Long> statusChangesByStatus,
        long catalogItemsRegistered,
        BigDecimal averageBasePrice,
        long totalAvailableCapacity) {
}
