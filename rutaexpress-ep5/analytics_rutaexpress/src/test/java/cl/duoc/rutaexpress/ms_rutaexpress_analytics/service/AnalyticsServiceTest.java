package cl.duoc.rutaexpress.ms_rutaexpress_analytics.service;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.dto.AnalyticsSummaryDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.CatalogItemEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.support.NonRecoverableEventException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnalyticsServiceTest {

    private final AnalyticsService service = new AnalyticsService();

    private ShipmentEvent shipment(String type, String tracking, String status) {
        return new ShipmentEvent(type, 1L, tracking, "a@b.cl", "Calle 1", status, Instant.now());
    }

    private CatalogItemEvent item(Long id, String price, Integer capacity) {
        return new CatalogItemEvent(CatalogItemEvent.CREATED, id, "Express",
                price == null ? null : new BigDecimal(price), capacity, Instant.now());
    }

    @Test
    void cuentaEnviosCreadosYCambiosDeEstado() {
        service.registerShipment(shipment(ShipmentEvent.CREATED, "TRK-1", "PENDIENTE"));
        service.registerShipment(shipment(ShipmentEvent.STATUS_CHANGED, "TRK-1", "en_ruta"));
        service.registerShipment(shipment(ShipmentEvent.STATUS_CHANGED, "TRK-1", "EN_RUTA"));
        service.registerShipment(shipment(ShipmentEvent.STATUS_CHANGED, "TRK-1", "ENTREGADO"));

        AnalyticsSummaryDTO s = service.summary();
        assertEquals(4, s.shipmentEventsProcessed());
        assertEquals(1, s.shipmentsCreated());
        assertEquals(2L, s.statusChangesByStatus().get("EN_RUTA"));
        assertEquals(1L, s.statusChangesByStatus().get("ENTREGADO"));
    }

    @Test
    void calculaPromedioDePrecioYCapacidadTotalDelCatalogo() {
        service.registerCatalogItem(item(1L, "1000", 10));
        service.registerCatalogItem(item(2L, "2000", 20));

        AnalyticsSummaryDTO s = service.summary();
        assertEquals(2, s.catalogItemsRegistered());
        assertEquals(new BigDecimal("1500.00"), s.averageBasePrice());
        assertEquals(30, s.totalAvailableCapacity());
    }

    @Test
    void resumenVacioNoDividePorCero() {
        assertEquals(BigDecimal.ZERO, service.summary().averageBasePrice());
    }

    @Test
    void eventoDeEnvioSinTrackingEsNoRecuperable() {
        assertThrows(NonRecoverableEventException.class,
                () -> service.registerShipment(shipment(ShipmentEvent.CREATED, " ", "PENDIENTE")));
    }

    @Test
    void eventoDeCatalogoConPrecioInvalidoEsNoRecuperable() {
        assertThrows(NonRecoverableEventException.class, () -> service.registerCatalogItem(item(1L, null, 5)));
        assertThrows(NonRecoverableEventException.class, () -> service.registerCatalogItem(item(null, "100", 5)));
        assertThrows(NonRecoverableEventException.class, () -> service.registerCatalogItem(item(1L, "-5", 5)));
    }
}
