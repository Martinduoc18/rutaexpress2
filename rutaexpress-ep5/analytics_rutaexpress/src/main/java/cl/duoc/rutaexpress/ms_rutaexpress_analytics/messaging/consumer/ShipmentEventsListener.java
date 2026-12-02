package cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.consumer;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.service.AnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor del tópico de envíos. Solo mensajería: deserializa (config) y delega en AnalyticsService.
 * Con concurrency=3 y 3 particiones cada hebra lee una partición; si se levanta una 2ª instancia del
 * microservicio, el group analytics-group reparte las particiones entre las instancias.
 */
@Component
public class ShipmentEventsListener {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventsListener.class);

    private final AnalyticsService analytics;

    public ShipmentEventsListener(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @KafkaListener(topics = "${app.kafka.topics.shipments-events}",
            groupId = "${app.kafka.groups.analytics}",
            containerFactory = "shipmentFactory")
    public void onEvent(ConsumerRecord<String, ShipmentEvent> record) {
        if (record.value() == null) {
            log.debug("Registro vacío ignorado ({}-{}@{})", record.topic(), record.partition(), record.offset());
            return;
        }
        analytics.registerShipment(record.value());
        log.info("ANALÍTICA envío {} {} (partición {}, offset {})", record.value().trackingNumber(),
                record.value().eventType(), record.partition(), record.offset());
    }
}
