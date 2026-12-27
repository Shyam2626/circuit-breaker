package com.practice.circuitBreaker;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CircuitBreakerLogger {

    private static final Logger log = LoggerFactory.getLogger(CircuitBreakerLogger.class);

    private final CircuitBreaker circuitBreaker;

    public CircuitBreakerLogger(CircuitBreakerRegistry registry) {
        this.circuitBreaker = registry.circuitBreaker("backendA");
    }

    @PostConstruct
    void registerListeners() {
        circuitBreaker.getEventPublisher()
                .onStateTransition(e -> log.info("State changed: {}", e.getStateTransition()))
                .onSuccess(e -> logTrialCall("SUCCESS"))
                .onError(e -> logTrialCall("FAILED: " + e.getThrowable().getMessage()));
    }

    private void logTrialCall(String result) {
        if (circuitBreaker.getState() == CircuitBreaker.State.HALF_OPEN) {
            log.info("HALF_OPEN trial call -> {}", result);
        }
    }
}
