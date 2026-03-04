package com.saas.customer.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

/**
 * Classe de base pour tous les tests d integration.
 *
 * - Demarre un vrai PostgreSQL via Testcontainers (Docker)
 * - Le container est partage entre toutes les classes de test (static)
 *   pour eviter de le redemarrer a chaque fois (gain de performance)
 * - Flyway migre la DB automatiquement au demarrage du contexte Spring
 * - MockMvc teste les endpoints HTTP sans demarrer un vrai serveur HTTP
 * - Profil test active application-test.properties
 *
 * IMPORTANT sur le TenantContext et MockMvc :
 * MockMvc execute les requetes dans un thread gere par Spring MVC.
 * Le TenantFilter est execute dans CE thread et lit les headers HTTP
 * pour alimenter le TenantContext via ThreadLocal.
 * On ne doit donc PAS alimenter TenantContext dans @BeforeEach —
 * il faut passer les headers directement dans chaque requete MockMvc.
 * C est le helper withTenant() ci-dessous qui s en charge.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    // static = un seul container PostgreSQL pour toute la suite
    // Si non static, Docker redemarre un container par classe de test
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("customer_db_test")
            .withUsername("postgres")
            .withPassword("secret");

    // Appele avant le demarrage du contexte Spring
    // Injecte dynamiquement l URL du container Testcontainers dans les properties
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",     postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled",      () -> "true");
        registry.add("spring.flyway.url",          postgres::getJdbcUrl);
        registry.add("spring.flyway.user",         postgres::getUsername);
        registry.add("spring.flyway.password",     postgres::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    // IDs fixes pour tous les tests — reproductibles et lisibles
    protected static final UUID TEST_TENANT_ID  = UUID.fromString("11111111-1111-1111-1111-111111111111");
    protected static final UUID TEST_USER_ID    = UUID.fromString("22222222-2222-2222-2222-222222222222");
    protected static final UUID OTHER_TENANT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    /**
     * Helper — injecte les headers tenant dans une requete MockMvc.
     * A utiliser sur chaque requete dans les tests d integration.
     *
     * Exemple :
     *   mockMvc.perform(withTenant(get("/api/customers")))
     *          .andExpect(status().isOk());
     */
    protected MockHttpServletRequestBuilder withTenant(MockHttpServletRequestBuilder request) {
        return request
                .header("X-Tenant-ID", TEST_TENANT_ID.toString())
                .header("X-User-ID",   TEST_USER_ID.toString());
    }

    /**
     * Helper — meme chose mais pour un autre tenant.
     * Utile pour tester l isolation multi-tenant.
     */
    protected MockHttpServletRequestBuilder withOtherTenant(MockHttpServletRequestBuilder request) {
        return request
                .header("X-Tenant-ID", OTHER_TENANT_ID.toString())
                .header("X-User-ID",   UUID.randomUUID().toString());
    }

    @AfterEach
    void clearTenantContext() {
        // Nettoyage defensif au cas ou un test alimenterait le contexte manuellement
        TenantContext.clear();
    }
}