package com.example.jreactortemplate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(TransactionalController.class)
public class TransactionalControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    public void contextLoads() {
        // Basic test to ensure controller context loads
        // Integration tests for transactional operations require database setup
    }
}
