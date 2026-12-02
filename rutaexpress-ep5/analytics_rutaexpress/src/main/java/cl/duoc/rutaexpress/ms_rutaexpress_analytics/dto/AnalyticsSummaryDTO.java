package cl.duoc.rutaexpress.ms_rutaexpress_analytics.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Resumen calculado a partir de los eventos Kafka. */
public record AnalyticsSummaryDTO(
        long shipmentEventsProcessed,
        long shipmentsCreated,
        Map<String, Long> statusChangesByStatus,
        long catalogItemsRegistered,
        BigDecimal averageBasePrice,
        long totalAvailableCapacity) {
}
