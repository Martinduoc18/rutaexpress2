package cl.duoc.rutaexpress.ms_rutaexpress_shipments.messaging;

import cl.duoc.rutaexpress.ms_rutaexpress_shipments.config.KafkaTopicsProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_shipments.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_shipments.messaging.producer.ShipmentKafkaProducer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShipmentKafkaProducerTest {

    private static final String TOPIC = "rutaexpress.shipments.events";

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, ShipmentEvent> template = mock(KafkaTemplate.class);

    private final ShipmentKafkaProducer producer = new ShipmentKafkaProducer(template,
            new KafkaTopicsProperties(new KafkaTopicsProperties.Topics(TOPIC)));

    @Test
    void publicaEnElTopicoUsandoElTrackingComoKey() {
        when(template.send(anyString(), anyString(), any(ShipmentEvent.class))).thenReturn(new CompletableFuture<>());

        producer.publish(ShipmentEvent.CREATED, MessagingTestSupport.shipment("PENDIENTE"));

        ArgumentCaptor<ShipmentEvent> captor = ArgumentCaptor.forClass(ShipmentEvent.class);
        verify(template).send(eq(TOPIC), eq("TRK-1"), captor.capture());
        assertEquals(ShipmentEvent.CREATED, captor.getValue().eventType());
        assertEquals("a@b.cl", captor.getValue().senderEmail());
    }

    @Test
    void publicaTodosLosEstadosSinFiltrar() {
        when(template.send(anyString(), anyString(), any(ShipmentEvent.class))).thenReturn(new CompletableFuture<>());

        producer.publish(ShipmentEvent.STATUS_CHANGED, MessagingTestSupport.shipment("PENDIENTE"));

        verify(template).send(eq(TOPIC), eq("TRK-1"), any(ShipmentEvent.class));
    }

    @Test
    void siKafkaFallaNoSePropagaLaExcepcion() {
        when(template.send(anyString(), anyString(), any(ShipmentEvent.class)))
                .thenThrow(new IllegalStateException("broker caído"));

        assertDoesNotThrow(() -> producer.publish(ShipmentEvent.CREATED, MessagingTestSupport.shipment("PENDIENTE")));
    }
}
