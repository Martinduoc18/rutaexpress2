package cl.duoc.rutaexpress.ms_rutaexpress_catalog.messaging;

import cl.duoc.rutaexpress.ms_rutaexpress_catalog.config.KafkaTopicsProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_catalog.dto.CatalogItemDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_catalog.messaging.event.CatalogItemEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_catalog.messaging.producer.CatalogKafkaProducer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogKafkaProducerTest {

    private static final String TOPIC = "rutaexpress.catalog.events";

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, CatalogItemEvent> template = mock(KafkaTemplate.class);

    private final CatalogKafkaProducer producer = new CatalogKafkaProducer(template,
            new KafkaTopicsProperties(new KafkaTopicsProperties.Topics(TOPIC)));

    private CatalogItemDTO item() {
        CatalogItemDTO dto = new CatalogItemDTO();
        dto.setId(7L);
        dto.setServiceName("Express 24h");
        dto.setBasePrice(new BigDecimal("4990"));
        dto.setAvailableCapacity(50);
        return dto;
    }

    @Test
    void publicaEnElTopicoUsandoElItemIdComoKey() {
        when(template.send(anyString(), anyString(), any(CatalogItemEvent.class))).thenReturn(new CompletableFuture<>());

        producer.publishCreated(item());

        ArgumentCaptor<CatalogItemEvent> captor = ArgumentCaptor.forClass(CatalogItemEvent.class);
        verify(template).send(eq(TOPIC), eq("7"), captor.capture());
        assertEquals(CatalogItemEvent.CREATED, captor.getValue().eventType());
        assertEquals("Express 24h", captor.getValue().serviceName());
    }

    @Test
    void siKafkaFallaNoSePropagaLaExcepcion() {
        when(template.send(anyString(), anyString(), any(CatalogItemEvent.class)))
                .thenThrow(new IllegalStateException("broker caído"));

        assertDoesNotThrow(() -> producer.publishCreated(item()));
    }
}
