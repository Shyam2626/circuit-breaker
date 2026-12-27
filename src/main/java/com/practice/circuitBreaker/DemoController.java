package com.practice.circuitBreaker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {

    @Autowired
    private ExternalServiceCaller externalServiceCaller;

    @GetMapping("/call-external-service")
    public String callExternalService () {
        return externalServiceCaller.callingExternalService();
    }
}
