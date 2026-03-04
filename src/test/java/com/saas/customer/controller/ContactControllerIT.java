package com.saas.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.customer.config.AbstractIntegrationTest;
import com.saas.customer.entity.Contact;
import com.saas.customer.entity.Customer;
import com.saas.customer.repository.ContactRepository;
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

@DisplayName("ContactController — Tests d integration")
class ContactControllerIT extends AbstractIntegrationTest {

    @Autowired CustomerRepository customerRepository;
    @Autowired ContactRepository  contactRepository;
    @Autowired ObjectMapper       objectMapper;

    private Customer customer;

    @BeforeEach
    void setUp() {
        contactRepository.deleteAll();
        customerRepository.deleteAll();
        customer = saveCustomer("Acme Corp", TEST_TENANT_ID);
    }

    // ─── POST /api/customers/{id}/contacts ────────────────────────────────────

    @Nested
    @DisplayName("POST /api/customers/{id}/contacts")
    class CreateContact {

        @Test
        @DisplayName("premier contact doit etre primary automatiquement")
        void firstContactShouldBePrimary() throws Exception {
            Map<String, Object> body = Map.of(
                    "firstName", "Jean",
                    "lastName",  "Dupont",
                    "email",     "jean@acme.com",
                    "role",      "DRH"
            );

            mockMvc.perform(withTenant(post("/api/customers/{id}/contacts", customer.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.firstName").value("Jean"))
                    .andExpect(jsonPath("$.isPrimary").value(true));
        }

        @Test
        @DisplayName("second contact ne doit pas etre primary par defaut")
        void secondContactShouldNotBePrimary() throws Exception {
            saveContact("Jean", "Dupont", true);

            Map<String, Object> body = Map.of(
                    "firstName", "Marie",
                    "lastName",  "Martin"
            );

            mockMvc.perform(withTenant(post("/api/customers/{id}/contacts", customer.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.isPrimary").value(false));
        }

        @Test
        @DisplayName("doit retourner 400 si firstName est absent")
        void shouldReturn400WhenFirstNameMissing() throws Exception {
            Map<String, Object> body = Map.of("lastName", "Dupont");

            mockMvc.perform(withTenant(post("/api/customers/{id}/contacts", customer.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.firstName").exists());
        }

        @Test
        @DisplayName("doit retourner 404 si le customer n existe pas")
        void shouldReturn404WhenCustomerNotFound() throws Exception {
            Map<String, Object> body = Map.of("firstName", "Jean", "lastName", "Dupont");

            mockMvc.perform(withTenant(post("/api/customers/{id}/contacts", UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── GET /api/customers/{id}/contacts ─────────────────────────────────────

    @Nested
    @DisplayName("GET /api/customers/{id}/contacts")
    class FindAllContacts {

        @Test
        @DisplayName("doit retourner tous les contacts du customer")
        void shouldReturnAllContacts() throws Exception {
            saveContact("Jean",  "Dupont", true);
            saveContact("Marie", "Martin", false);

            mockMvc.perform(withTenant(get("/api/customers/{id}/contacts", customer.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].firstName", containsInAnyOrder("Jean", "Marie")));
        }

        @Test
        @DisplayName("doit retourner une liste vide si aucun contact")
        void shouldReturnEmptyListWhenNoContacts() throws Exception {
            mockMvc.perform(withTenant(get("/api/customers/{id}/contacts", customer.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("doit retourner 404 si le customer n existe pas")
        void shouldReturn404WhenCustomerNotFound() throws Exception {
            mockMvc.perform(withTenant(get("/api/customers/{id}/contacts", UUID.randomUUID())))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── GET /api/customers/{id}/contacts/{contactId} ─────────────────────────

    @Nested
    @DisplayName("GET /api/customers/{id}/contacts/{contactId}")
    class FindContactById {

        @Test
        @DisplayName("doit retourner le contact si trouve")
        void shouldReturnContact() throws Exception {
            Contact jean = saveContact("Jean", "Dupont", true);

            mockMvc.perform(withTenant(get("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), jean.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstName").value("Jean"))
                    .andExpect(jsonPath("$.fullName").value("Jean Dupont"));
        }

        @Test
        @DisplayName("doit retourner 404 si non trouve")
        void shouldReturn404WhenNotFound() throws Exception {
            mockMvc.perform(withTenant(get("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), UUID.randomUUID())))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── PUT /api/customers/{id}/contacts/{contactId} ─────────────────────────

    @Nested
    @DisplayName("PUT /api/customers/{id}/contacts/{contactId}")
    class UpdateContact {

        @Test
        @DisplayName("doit mettre a jour les infos du contact")
        void shouldUpdateContact() throws Exception {
            Contact jean = saveContact("Jean", "Dupont", true);

            Map<String, Object> body = Map.of(
                    "firstName", "Jean-Pierre",
                    "lastName",  "Dupont",
                    "role",      "CEO"
            );

            mockMvc.perform(withTenant(put("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), jean.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstName").value("Jean-Pierre"))
                    .andExpect(jsonPath("$.role").value("CEO"))
                    // isPrimary ne doit pas changer via PUT
                    .andExpect(jsonPath("$.isPrimary").value(true));
        }
    }

    // ─── PATCH /api/customers/{id}/contacts/{contactId}/primary ──────────────

    @Nested
    @DisplayName("PATCH /api/customers/{id}/contacts/{contactId}/primary")
    class SetPrimary {

        @Test
        @DisplayName("doit changer le contact primary")
        void shouldChangePrimaryContact() throws Exception {
            Contact jean  = saveContact("Jean",  "Dupont", true);
            Contact marie = saveContact("Marie", "Martin", false);

            mockMvc.perform(withTenant(patch("/api/customers/{id}/contacts/{contactId}/primary",
                            customer.getId(), marie.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isPrimary").value(true))
                    .andExpect(jsonPath("$.firstName").value("Marie"));

            // Verifie en DB
            assertThat(contactRepository.findById(jean.getId()).get().isPrimary()).isFalse();
            assertThat(contactRepository.findById(marie.getId()).get().isPrimary()).isTrue();
        }

        @Test
        @DisplayName("doit etre idempotent si deja primary")
        void shouldBeIdempotentWhenAlreadyPrimary() throws Exception {
            Contact jean = saveContact("Jean", "Dupont", true);

            mockMvc.perform(withTenant(patch("/api/customers/{id}/contacts/{contactId}/primary",
                            customer.getId(), jean.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isPrimary").value(true));
        }
    }

    // ─── DELETE /api/customers/{id}/contacts/{contactId} ─────────────────────

    @Nested
    @DisplayName("DELETE /api/customers/{id}/contacts/{contactId}")
    class DeleteContact {

        @Test
        @DisplayName("supprimer le primary doit auto-assigner le suivant")
        void deletingPrimaryShouldAutoAssignNext() throws Exception {
            Contact jean  = saveContact("Jean",  "Dupont", true);
            Contact marie = saveContact("Marie", "Martin", false);

            mockMvc.perform(withTenant(delete("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), jean.getId())))
                    .andExpect(status().isNoContent());

            assertThat(contactRepository.findById(jean.getId())).isEmpty();
            assertThat(contactRepository.findById(marie.getId()).get().isPrimary()).isTrue();
        }

        @Test
        @DisplayName("doit retourner 204 apres suppression")
        void shouldReturn204() throws Exception {
            Contact jean = saveContact("Jean", "Dupont", true);

            mockMvc.perform(withTenant(delete("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), jean.getId())))
                    .andExpect(status().isNoContent());

            assertThat(contactRepository.findById(jean.getId())).isEmpty();
        }

        @Test
        @DisplayName("doit retourner 404 si le contact n existe pas")
        void shouldReturn404WhenNotFound() throws Exception {
            mockMvc.perform(withTenant(delete("/api/customers/{id}/contacts/{contactId}",
                            customer.getId(), UUID.randomUUID())))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Customer saveCustomer(String name, UUID tenantId) {
        Customer c = new Customer();
        c.setTenantId(tenantId);
        c.setName(name);
        c.setCountry("France");
        return customerRepository.save(c);
    }

    private Contact saveContact(String firstName, String lastName, boolean primary) {
        Contact contact = new Contact();
        contact.setTenantId(TEST_TENANT_ID);
        contact.setFirstName(firstName);
        contact.setLastName(lastName);
        contact.setPrimary(primary);
        contact.setCustomer(customer);
        return contactRepository.save(contact);
    }
}