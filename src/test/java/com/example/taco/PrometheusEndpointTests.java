package com.example.taco;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the Prometheus endpoint over real HTTP. Note: metrics export is
 * disabled by default in @SpringBootTest contexts, so this test needs
 * {@code @AutoConfigureObservability} to expose /actuator/prometheus.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "taco.preparation.min-millis=50",
        "taco.preparation.max-millis=100"
})
@AutoConfigureObservability
class PrometheusEndpointTests {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void prometheusEndpointExposesTacoMetrics() {
        rest.postForEntity("/api/orders",
                new OrderRequest("Metric", new OrderRequest.Item("pollo", 1)), Object.class);

        ResponseEntity<String> response = rest.getForEntity("/actuator/prometheus", String.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody())
                .contains("taco_orders_placed_total")
                .contains("taco_orders_active")
                .contains("taco_orders_preparation_seconds")
                .contains("application=\"taco-app\"");
    }

    /**
     * Prometheus scrapes {@code /metrics} directly — it must serve the same
     * exposition format, not the JSON metric index from the actuator.
     */
    @Test
    void metricsEndpointServesPrometheusFormatAtRoot() {
        rest.postForEntity("/api/orders",
                new OrderRequest("Metric", new OrderRequest.Item("birria", 2)), Object.class);

        ResponseEntity<String> response = rest.getForEntity("/metrics", String.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(String.valueOf(response.getHeaders().getContentType()))
                .startsWith("text/plain")
                .contains("version=0.0.4");
        assertThat(response.getBody())
                .contains("taco_orders_placed_total")
                .contains("application=\"taco-app\"");
    }

    record OrderRequest(String customerName, Item... items) {
        record Item(String tacoId, int quantity) {
        }
    }
}
