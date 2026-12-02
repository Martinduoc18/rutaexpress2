package cl.duoc.rutaexpress.bff.service;

import cl.duoc.rutaexpress.bff.dto.AnalyticsSummaryDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Consulta a ms-rutaexpress-analytics (consumidor Kafka), reenviando el JWT del IDaaS. */
@Service
public class AnalyticsClientService {

    private final RestClient restClient;

    public AnalyticsClientService(@Qualifier("analyticsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AnalyticsSummaryDTO getSummary() {
        return restClient.get()
                .uri("/api/v1/analytics/summary")
                .retrieve()
                .body(AnalyticsSummaryDTO.class);
    }
}
