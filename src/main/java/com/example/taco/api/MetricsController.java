package com.example.taco.api;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the Prometheus scrape endpoint at {@code /metrics} in the Prometheus
 * text exposition format, so Prometheus can scrape {@code /metrics} directly.
 * {@code /actuator/prometheus} keeps working as well.
 */
@RestController
public class MetricsController {

    /** Prometheus text exposition format (version 0.0.4). */
    static final String PROMETHEUS_CONTENT_TYPE = "text/plain; version=0.0.4; charset=utf-8";

    /**
     * Looked up lazily: metrics export can be disabled (e.g. in plain
     * {@code @SpringBootTest} contexts), in which case no registry bean exists.
     */
    private final ObjectProvider<PrometheusMeterRegistry> registryProvider;

    public MetricsController(ObjectProvider<PrometheusMeterRegistry> registryProvider) {
        this.registryProvider = registryProvider;
    }

    @GetMapping(value = "/metrics", produces = PROMETHEUS_CONTENT_TYPE)
    public ResponseEntity<String> scrape() {
        PrometheusMeterRegistry registry = registryProvider.getIfAvailable();
        if (registry == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Prometheus metrics export is disabled\n");
        }
        return ResponseEntity.ok().body(registry.scrape());
    }
}
