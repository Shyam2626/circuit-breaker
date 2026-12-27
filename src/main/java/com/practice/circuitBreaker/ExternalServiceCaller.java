package com.practice.circuitBreaker;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ExternalServiceCaller {

    private final RestClient restClient = RestClient.create();

    @CircuitBreaker(name = "backendA", fallbackMethod = "fallback") // backendA is just a name for the circuit breaker.
    public String callingExternalService () {
        return restClient.get()
                .uri("http://localhost:8086/call")
                .retrieve()
                .body(String.class);
    }

    public String fallback(Exception ex) {
        return "Service unavailable";
    }
}
