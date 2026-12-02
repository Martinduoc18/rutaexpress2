package cl.duoc.rutaexpress.bff.controller;

import cl.duoc.rutaexpress.bff.dto.AnalyticsSummaryDTO;
import cl.duoc.rutaexpress.bff.service.AnalyticsClientService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bff/analytics")
public class BffAnalyticsController {

    private final AnalyticsClientService analyticsClientService;

    public BffAnalyticsController(AnalyticsClientService analyticsClientService) {
        this.analyticsClientService = analyticsClientService;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryDTO> getSummary() {
        return ResponseEntity.ok(analyticsClientService.getSummary());
    }
}
