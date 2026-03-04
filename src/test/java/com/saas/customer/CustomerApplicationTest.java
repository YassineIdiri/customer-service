package com.saas.customer;

import com.saas.customer.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * Verifie que le contexte Spring Boot demarre correctement.
 * Si ce test passe, toute la configuration (JPA, Flyway, Security...) est valide.
 */
class CustomerApplicationTest extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // Si le contexte Spring demarre sans exception, le test passe
    }
}