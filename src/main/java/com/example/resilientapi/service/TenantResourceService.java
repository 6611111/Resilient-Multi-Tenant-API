package com.example.resilientapi.service;

import com.example.resilientapi.bulkhead.TenantBulkheadManager;
import com.example.resilientapi.model.TenantResource;
import com.example.resilientapi.repository.TenantResourceRepository;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
@Slf4j
public class TenantResourceService {

    @Autowired
    private TenantResourceRepository repository;

    @Autowired
    private TenantBulkheadManager bulkheadManager;

    private final Map<String, CircuitBreaker> circuitBreakers = new ConcurrentHashMap<>();
    private final Map<String, TimeLimiter> timeLimiters = new ConcurrentHashMap<>();

    private final CircuitBreakerConfig cbConfig = CircuitBreakerConfig.custom()
            .failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(10))
            .slidingWindowSize(10)
            .build();

    private final TimeLimiterConfig tlConfig = TimeLimiterConfig.custom()
            .timeoutDuration(Duration.ofSeconds(3))
            .build();

    public TenantResource save(TenantResource resource, String tenantId) {
        log.info("Saving resource for tenant: {}", tenantId);
        resource.setTenantId(tenantId);
        return repository.save(resource);
    }

    public CompletableFuture<List<TenantResource>> getResources(String tenantId) {
        log.info("Fetching resources for tenant: {}", tenantId);
        
        Bulkhead bulkhead = bulkheadManager.getBulkhead(tenantId);
        CircuitBreaker circuitBreaker = getCircuitBreaker(tenantId);
        TimeLimiter timeLimiter = getTimeLimiter(tenantId);

        // 1. Base logic
        Supplier<List<TenantResource>> baseSupplier = () -> {
            try {
                // Simulate slow processing (2 seconds)
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return repository.findByTenantId(tenantId);
        };

        // 2. Decorate with Bulkhead and Circuit Breaker
        Supplier<List<TenantResource>> resilientSupplier = 
            Bulkhead.decorateSupplier(bulkhead, 
                CircuitBreaker.decorateSupplier(circuitBreaker, baseSupplier));

        // 3. Wrap in Async call and apply TimeLimiter
        Supplier<CompletableFuture<List<TenantResource>>> futureSupplier = 
            () -> CompletableFuture.supplyAsync(resilientSupplier);

        return TimeLimiter.decorateFutureSupplier(timeLimiter, futureSupplier)
                .get();
    }

    private List<TenantResource> fallbackResources(String tenantId, Throwable t) {
        log.error("Fallback triggered for tenant {}: {}", tenantId, t.getMessage());
        return List.of(new TenantResource(tenantId, "Fallback Data", "System is currently busy or experiencing issues."));
    }

    private CircuitBreaker getCircuitBreaker(String tenantId) {
        return circuitBreakers.computeIfAbsent(tenantId, id -> 
            CircuitBreaker.of("cb-" + id, cbConfig)
        );
    }

    private TimeLimiter getTimeLimiter(String tenantId) {
        return timeLimiters.computeIfAbsent(tenantId, id -> 
            TimeLimiter.of("tl-" + id, tlConfig)
        );
    }
}
