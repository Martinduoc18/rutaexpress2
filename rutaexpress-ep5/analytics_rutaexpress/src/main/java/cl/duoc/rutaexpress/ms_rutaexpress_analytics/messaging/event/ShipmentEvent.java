package cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event;

import java.time.Instant;

/** Evento publicado por ms-rutaexpress-shipments en rutaexpress.shipments.events (mismo contrato JSON). */
public record ShipmentEvent(
        String eventType,
        Long shipmentId,
        String trackingNumber,
        String senderEmail,
        String recipientAddress,
        String status,
        Instant occurredAt) {

    public static final String CREATED = "SHIPMENT_CREATED";
    public static final String STATUS_CHANGED = "SHIPMENT_STATUS_CHANGED";
}
