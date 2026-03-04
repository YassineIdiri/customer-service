package com.saas.customer.service;

import com.saas.customer.config.TenantContext;
import com.saas.customer.entity.Contact;
import com.saas.customer.entity.Customer;
import com.saas.customer.dto.CustomerDTOs.*;
import com.saas.customer.exception.ContactNotFoundException;
import com.saas.customer.exception.CustomerNotFoundException;
import com.saas.customer.mapper.ContactMapper;
import com.saas.customer.repository.ContactRepository;
import com.saas.customer.repository.CustomerRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ContactService — Tests unitaires")
class ContactServiceTest {

    @Mock ContactRepository  contactRepository;
    @Mock CustomerRepository customerRepository;
    @Mock ContactMapper      contactMapper;

    @InjectMocks ContactService contactService;

    private final UUID tenantId   = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private final UUID userId     = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private final UUID customerId = UUID.randomUUID();
    private final UUID contactId  = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId.toString(), userId.toString());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    // ─── create ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("premier contact doit devenir primary automatiquement")
        void firstContactShouldBePrimaryAutomatically() {
            Customer customer = buildCustomer();
            Contact contact = new Contact();
            CreateContactRequest request = buildCreateRequest(null);

            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.of(customer));
            when(contactMapper.toEntity(request)).thenReturn(contact);
            when(contactRepository.existsByCustomer_IdAndTenantIdAndPrimaryTrue(customerId, tenantId))
                    .thenReturn(false);
            when(customerRepository.save(any())).thenReturn(customer);
            when(contactMapper.toResponse(contact)).thenReturn(mock(ContactResponse.class));

            contactService.create(customerId, request);

            assertThat(contact.isPrimary()).isTrue();
        }

        @Test
        @DisplayName("second contact ne doit pas etre primary si un primary existe deja")
        void secondContactShouldNotBePrimaryWhenOneExists() {
            Customer customer = buildCustomer();
            Contact contact = new Contact();
            CreateContactRequest request = buildCreateRequest(null);

            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.of(customer));
            when(contactMapper.toEntity(request)).thenReturn(contact);
            when(contactRepository.existsByCustomer_IdAndTenantIdAndPrimaryTrue(customerId, tenantId))
                    .thenReturn(true);
            when(customerRepository.save(any())).thenReturn(customer);
            when(contactMapper.toResponse(contact)).thenReturn(mock(ContactResponse.class));

            contactService.create(customerId, request);

            assertThat(contact.isPrimary()).isFalse();
        }

        @Test
        @DisplayName("isPrimary=true doit depromouvoir les autres contacts")
        void whenIsPrimaryTrueShouldResetOthers() {
            Customer customer = buildCustomer();
            Contact contact = new Contact();
            CreateContactRequest request = buildCreateRequest(true);

            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.of(customer));
            when(contactMapper.toEntity(request)).thenReturn(contact);
            when(customerRepository.save(any())).thenReturn(customer);
            when(contactMapper.toResponse(contact)).thenReturn(mock(ContactResponse.class));

            contactService.create(customerId, request);

            verify(contactRepository).resetPrimaryForCustomer(customerId, tenantId);
            assertThat(contact.isPrimary()).isTrue();
        }

        @Test
        @DisplayName("doit lever CustomerNotFoundException si le customer n existe pas")
        void shouldThrowWhenCustomerNotFound() {
            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> contactService.create(customerId, buildCreateRequest(null)))
                    .isInstanceOf(CustomerNotFoundException.class);
        }
    }

    // ─── setPrimary ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("setPrimary()")
    class SetPrimary {

        @Test
        @DisplayName("doit depromouvoir l ancien et promouvoir le nouveau")
        void shouldResetOldAndPromoteNew() {
            Contact contact = buildContact(false);

            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.of(contact));
            when(contactRepository.save(contact)).thenReturn(contact);
            when(contactMapper.toResponse(contact)).thenReturn(mock(ContactResponse.class));

            contactService.setPrimary(customerId, contactId);

            verify(contactRepository).resetPrimaryForCustomer(customerId, tenantId);
            assertThat(contact.isPrimary()).isTrue();
        }

        @Test
        @DisplayName("doit etre idempotent si deja primary")
        void shouldBeIdempotentWhenAlreadyPrimary() {
            Contact contact = buildContact(true);

            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.of(contact));
            when(contactMapper.toResponse(contact)).thenReturn(mock(ContactResponse.class));

            contactService.setPrimary(customerId, contactId);

            verify(contactRepository, never()).resetPrimaryForCustomer(any(), any());
            verify(contactRepository, never()).save(any());
        }

        @Test
        @DisplayName("doit lever ContactNotFoundException si non trouve")
        void shouldThrowWhenNotFound() {
            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> contactService.setPrimary(customerId, contactId))
                    .isInstanceOf(ContactNotFoundException.class);
        }
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("supprimer le primary doit auto-assigner le suivant")
        void deletingPrimaryShouldAutoAssignNext() {
            Contact primaryContact = buildContact(true);
            Contact otherContact   = buildContact(false);

            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.of(primaryContact));
            when(contactRepository.findAllByCustomer_IdAndTenantId(customerId, tenantId))
                    .thenReturn(List.of(otherContact));

            contactService.delete(customerId, contactId);

            verify(contactRepository).delete(primaryContact);
            assertThat(otherContact.isPrimary()).isTrue();
            verify(contactRepository).save(otherContact);
        }

        @Test
        @DisplayName("supprimer un non-primary ne doit pas changer le primary")
        void deletingNonPrimaryShouldNotAffectPrimary() {
            Contact nonPrimary = buildContact(false);

            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.of(nonPrimary));

            contactService.delete(customerId, contactId);

            verify(contactRepository).delete(nonPrimary);
            verify(contactRepository, never()).findAllByCustomer_IdAndTenantId(any(), any());
            verify(contactRepository, never()).save(any());
        }

        @Test
        @DisplayName("doit lever ContactNotFoundException si non trouve")
        void shouldThrowWhenNotFound() {
            when(contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> contactService.delete(customerId, contactId))
                    .isInstanceOf(ContactNotFoundException.class);
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Customer buildCustomer() {
        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setTenantId(tenantId);
        customer.setName("Acme Corp");
        return customer;
    }

    private Contact buildContact(boolean primary) {
        Contact contact = new Contact();
        contact.setId(contactId);
        contact.setTenantId(tenantId);
        contact.setFirstName("Jean");
        contact.setLastName("Dupont");
        contact.setPrimary(primary);
        return contact;
    }

    private CreateContactRequest buildCreateRequest(Boolean isPrimary) {
        return new CreateContactRequest("Jean", "Dupont", "jean@test.com", null, "DRH", isPrimary);
    }
}