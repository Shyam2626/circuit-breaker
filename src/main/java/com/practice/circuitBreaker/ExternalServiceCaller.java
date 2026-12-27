package com.practice.circuitBreaker;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Service
public class ExternalServiceCaller {

    private final RestClient restClient = RestClient.builder()
            .requestFactory(requestFactory())
            .build();

    private static SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(2));
        return factory;
    }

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
