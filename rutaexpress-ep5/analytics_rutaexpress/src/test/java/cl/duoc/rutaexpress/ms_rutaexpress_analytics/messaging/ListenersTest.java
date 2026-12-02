package cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.consumer.CatalogEventsListener;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.consumer.ShipmentEventsListener;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.CatalogItemEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.service.AnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Los listeners solo delegan: la lógica vive en AnalyticsService. */
class ListenersTest {

    private final AnalyticsService analytics = mock(AnalyticsService.class);

    @Test
    void shipmentListenerDelegaEnElServicio() {
        ShipmentEvent event = new ShipmentEvent(ShipmentEvent.CREATED, 1L, "TRK-1", "a@b.cl", "Calle 1", "PENDIENTE", Instant.now());
        new ShipmentEventsListener(analytics).onEvent(new ConsumerRecord<>("rutaexpress.shipments.events", 0, 5L, "TRK-1", event));

        verify(analytics).registerShipment(event);
    }

    @Test
    void tombstoneDeCatalogoSeIgnora() {
        new CatalogEventsListener(analytics).onEvent(new ConsumerRecord<>("rutaexpress.catalog.events", 0, 1L, "7", null));

        verify(analytics, never()).registerCatalogItem(any());
    }

    @Test
    void catalogListenerDelegaEnElServicio() {
        CatalogItemEvent event = new CatalogItemEvent(CatalogItemEvent.CREATED, 7L, "Express", new BigDecimal("100"), 5, Instant.now());
        new CatalogEventsListener(analytics).onEvent(new ConsumerRecord<>("rutaexpress.catalog.events", 1, 2L, "7", event));

        verify(analytics).registerCatalogItem(event);
        assertEquals(7L, event.itemId());
    }
}
