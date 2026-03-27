package com.example.resilientapi.bulkhead;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Component
public class TenantBulkheadManager {

    private final Map<String, Bulkhead> tenantBulkheads = new ConcurrentHashMap<>();
    private final BulkheadConfig defaultConfig = BulkheadConfig.custom()
            .maxConcurrentCalls(5)
            .maxWaitDuration(Duration.ZERO)
            .build();

    public Bulkhead getBulkhead(String tenantId) {
        return tenantBulkheads.computeIfAbsent(tenantId, id -> 
            Bulkhead.of("bulkhead-" + id, defaultConfig)
        );
    }
}
