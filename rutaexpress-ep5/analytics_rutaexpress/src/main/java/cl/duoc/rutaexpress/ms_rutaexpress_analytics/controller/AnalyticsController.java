package cl.duoc.rutaexpress.ms_rutaexpress_analytics.controller;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.dto.AnalyticsSummaryDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/v1/analytics/summary -> métricas calculadas a partir de los eventos Kafka (requiere JWT). */
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryDTO> summary() {
        return ResponseEntity.ok(service.summary());
    }
}
