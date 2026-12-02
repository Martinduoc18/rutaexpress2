package cl.duoc.rutaexpress.ms_rutaexpress_analytics.service;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.dto.AnalyticsSummaryDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.CatalogItemEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.support.NonRecoverableEventException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Lógica de negocio de la analítica. No conoce Kafka: los listeners solo le entregan eventos
 * ya deserializados. Es thread-safe porque los listeners corren con varias hebras.
 *
 * Un evento inválido lanza NonRecoverableEventException: el error handler lo envía a la DLT
 * sin reintentarlo.
 */
@Service
public class AnalyticsService {

    private final LongAdder shipmentEvents = new LongAdder();
    private final LongAdder shipmentsCreated = new LongAdder();
    private final Map<String, LongAdder> statusChanges = new ConcurrentHashMap<>();

    private long catalogItems;
    private BigDecimal priceSum = BigDecimal.ZERO;
    private long capacitySum;

    public void registerShipment(ShipmentEvent event) {
        if (event.eventType() == null || event.eventType().isBlank()) {
            throw new NonRecoverableEventException("Evento de envío sin eventType: " + event);
        }
        if (event.trackingNumber() == null || event.trackingNumber().isBlank()) {
            throw new NonRecoverableEventException("Evento de envío sin trackingNumber: " + event);
        }
        shipmentEvents.increment();
        if (ShipmentEvent.CREATED.equals(event.eventType())) {
            shipmentsCreated.increment();
        } else if (ShipmentEvent.STATUS_CHANGED.equals(event.eventType())) {
            String status = event.status() == null || event.status().isBlank() ? "SIN_ESTADO" : event.status().toUpperCase();
            statusChanges.computeIfAbsent(status, s -> new LongAdder()).increment();
        }
    }

    public synchronized void registerCatalogItem(CatalogItemEvent event) {
        if (event.itemId() == null) {
            throw new NonRecoverableEventException("Evento de catálogo sin itemId: " + event);
        }
        if (event.basePrice() == null || event.basePrice().signum() < 0) {
            throw new NonRecoverableEventException("Evento de catálogo con precio inválido: " + event);
        }
        catalogItems++;
        priceSum = priceSum.add(event.basePrice());
        capacitySum += event.availableCapacity() == null ? 0 : event.availableCapacity();
    }

    public synchronized AnalyticsSummaryDTO summary() {
        Map<String, Long> byStatus = new TreeMap<>();
        statusChanges.forEach((status, count) -> byStatus.put(status, count.sum()));
        BigDecimal average = catalogItems == 0
                ? BigDecimal.ZERO
                : priceSum.divide(BigDecimal.valueOf(catalogItems), 2, RoundingMode.HALF_UP);
        return new AnalyticsSummaryDTO(shipmentEvents.sum(), shipmentsCreated.sum(), byStatus,
                catalogItems, average, capacitySum);
    }
}
