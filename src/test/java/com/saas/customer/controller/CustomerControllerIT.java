package com.saas.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.customer.config.AbstractIntegrationTest;
import com.saas.customer.entity.Customer;
import com.saas.customer.repository.CustomerRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("CustomerController — Tests d integration")
class CustomerControllerIT extends AbstractIntegrationTest {

    @Autowired CustomerRepository customerRepository;
    @Autowired ObjectMapper       objectMapper;

    @BeforeEach
    void cleanDb() {
        customerRepository.deleteAll();
    }

    // ─── POST /api/customers ──────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/customers")
    class CreateCustomer {

        @Test
        @DisplayName("doit creer un customer et retourner 201")
        void shouldCreateAndReturn201() throws Exception {
            Map<String, Object> body = Map.of(
                    "name",    "Acme Corp",
                    "email",   "acme@example.com",
                    "phone",   "+33612345678",
                    "city",    "Paris",
                    "country", "France"
            );

            mockMvc.perform(withTenant(post("/api/customers"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.name").value("Acme Corp"))
                    .andExpect(jsonPath("$.email").value("acme@example.com"))
                    .andExpect(jsonPath("$.contacts").isArray());

            assertThat(customerRepository.findAll()).hasSize(1);
            assertThat(customerRepository.findAll().get(0).getTenantId()).isEqualTo(TEST_TENANT_ID);
        }

        @Test
        @DisplayName("doit retourner 400 si le nom est absent")
        void shouldReturn400WhenNameMissing() throws Exception {
            Map<String, Object> body = Map.of("email", "acme@example.com");

            mockMvc.perform(withTenant(post("/api/customers"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.name").exists());
        }

        @Test
        @DisplayName("doit retourner 403 si les headers tenant sont absents")
        void shouldReturn403WhenTenantHeadersMissing() throws Exception {
            Map<String, Object> body = Map.of("name", "Acme Corp");

            mockMvc.perform(post("/api/customers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isForbidden());
        }
    }

    // ─── GET /api/customers ───────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/customers")
    class FindAllCustomers {

        @Test
        @DisplayName("doit retourner uniquement les customers du tenant courant")
        void shouldReturnOnlyCurrentTenantCustomers() throws Exception {
            saveCustomer("Acme Corp",  "acme@test.com",  TEST_TENANT_ID);
            saveCustomer("Beta Ltd",   "beta@test.com",  TEST_TENANT_ID);
            saveCustomer("Autre SARL", "autre@test.com", OTHER_TENANT_ID);

            mockMvc.perform(withTenant(get("/api/customers")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(2)))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.content[*].name", not(hasItem("Autre SARL"))));
        }

        @Test
        @DisplayName("doit filtrer par terme de recherche")
        void shouldFilterBySearchTerm() throws Exception {
            saveCustomer("Acme Corp",   "acme@test.com", TEST_TENANT_ID);
            saveCustomer("Beta Studio", "beta@test.com", TEST_TENANT_ID);

            mockMvc.perform(withTenant(get("/api/customers"))
                            .param("search", "acme"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].name").value("Acme Corp"));
        }

        @Test
        @DisplayName("doit paginer les resultats")
        void shouldPaginateResults() throws Exception {
            for (int i = 1; i <= 5; i++) {
                saveCustomer("Company " + i, "company" + i + "@test.com", TEST_TENANT_ID);
            }

            mockMvc.perform(withTenant(get("/api/customers"))
                            .param("page", "0")
                            .param("size", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(3)))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.last").value(false));
        }
    }

    // ─── GET /api/customers/{id} ──────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/customers/{id}")
    class FindCustomerById {

        @Test
        @DisplayName("doit retourner le customer si trouve")
        void shouldReturnCustomerWhenFound() throws Exception {
            Customer saved = saveCustomer("Acme Corp", "acme@test.com", TEST_TENANT_ID);

            mockMvc.perform(withTenant(get("/api/customers/{id}", saved.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(saved.getId().toString()))
                    .andExpect(jsonPath("$.name").value("Acme Corp"));
        }

        @Test
        @DisplayName("doit retourner 404 si non trouve")
        void shouldReturn404WhenNotFound() throws Exception {
            mockMvc.perform(withTenant(get("/api/customers/{id}", UUID.randomUUID())))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("doit retourner 404 pour un customer d un autre tenant")
        void shouldReturn404ForOtherTenantCustomer() throws Exception {
            Customer otherTenantCustomer = saveCustomer("Secret Corp", "secret@test.com", OTHER_TENANT_ID);

            mockMvc.perform(withTenant(get("/api/customers/{id}", otherTenantCustomer.getId())))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── PUT /api/customers/{id} ──────────────────────────────────────────────

    @Nested
    @DisplayName("PUT /api/customers/{id}")
    class UpdateCustomer {

        @Test
        @DisplayName("doit mettre a jour le customer")
        void shouldUpdateCustomer() throws Exception {
            Customer saved = saveCustomer("Acme Corp", "acme@test.com", TEST_TENANT_ID);

            Map<String, Object> body = Map.of(
                    "name",  "Acme Corp Updated",
                    "email", "new@acme.com"
            );

            mockMvc.perform(withTenant(put("/api/customers/{id}", saved.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Acme Corp Updated"))
                    .andExpect(jsonPath("$.email").value("new@acme.com"));
        }

        @Test
        @DisplayName("ne doit pas modifier un customer d un autre tenant")
        void shouldNotUpdateOtherTenantCustomer() throws Exception {
            Customer otherTenantCustomer = saveCustomer("Other Corp", "other@test.com", OTHER_TENANT_ID);
            Map<String, Object> body = Map.of("name", "Hacked");

            mockMvc.perform(withTenant(put("/api/customers/{id}", otherTenantCustomer.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── DELETE /api/customers/{id} ───────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /api/customers/{id}")
    class DeleteCustomer {

        @Test
        @DisplayName("doit supprimer le customer et retourner 204")
        void shouldDeleteAndReturn204() throws Exception {
            Customer saved = saveCustomer("Acme Corp", "acme@test.com", TEST_TENANT_ID);

            mockMvc.perform(withTenant(delete("/api/customers/{id}", saved.getId())))
                    .andExpect(status().isNoContent());

            assertThat(customerRepository.findById(saved.getId())).isEmpty();
        }

        @Test
        @DisplayName("ne doit pas supprimer un customer d un autre tenant")
        void shouldNotDeleteOtherTenantCustomer() throws Exception {
            Customer otherTenantCustomer = saveCustomer("Other Corp", "other@test.com", OTHER_TENANT_ID);

            mockMvc.perform(withTenant(delete("/api/customers/{id}", otherTenantCustomer.getId())))
                    .andExpect(status().isNotFound());

            assertThat(customerRepository.findById(otherTenantCustomer.getId())).isPresent();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Customer saveCustomer(String name, String email, UUID tenantId) {
        Customer customer = new Customer();
        customer.setTenantId(tenantId);
        customer.setName(name);
        customer.setEmail(email);
        customer.setCountry("France");
        return customerRepository.save(customer);
    }
}