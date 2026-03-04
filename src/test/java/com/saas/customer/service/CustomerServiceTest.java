package com.saas.customer.service;

import com.saas.customer.config.TenantContext;
import com.saas.customer.entity.Customer;
import com.saas.customer.dto.CustomerDTOs.*;
import com.saas.customer.exception.CustomerNotFoundException;
import com.saas.customer.mapper.CustomerMapper;
import com.saas.customer.repository.CustomerRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerService — Tests unitaires")
class CustomerServiceTest {

    @Mock CustomerRepository customerRepository;
    @Mock CustomerMapper     customerMapper;

    @InjectMocks CustomerService customerService;

    private final UUID tenantId   = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private final UUID userId     = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private final UUID customerId = UUID.randomUUID();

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
        @DisplayName("doit forcer le tenantId depuis le contexte")
        void shouldForceTenantIdFromContext() {
            CreateCustomerRequest request = buildCreateRequest("Acme Corp", "acme@test.com");
            Customer customer = new Customer();
            CustomerResponse expectedResponse = mock(CustomerResponse.class);

            when(customerMapper.toEntity(request)).thenReturn(customer);
            when(customerRepository.save(any())).thenReturn(customer);
            when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

            customerService.create(request);

            assertThat(customer.getTenantId()).isEqualTo(tenantId);
            verify(customerRepository).save(customer);
        }

        @Test
        @DisplayName("doit retourner le CustomerResponse apres creation")
        void shouldReturnResponseAfterCreation() {
            CreateCustomerRequest request = buildCreateRequest("Acme Corp", "acme@test.com");
            Customer customer = new Customer();
            CustomerResponse expectedResponse = mock(CustomerResponse.class);

            when(customerMapper.toEntity(request)).thenReturn(customer);
            when(customerRepository.save(any())).thenReturn(customer);
            when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

            CustomerResponse result = customerService.create(request);

            assertThat(result).isEqualTo(expectedResponse);
        }
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("findById()")
    class FindById {

        @Test
        @DisplayName("doit retourner le customer si trouve")
        void shouldReturnCustomerWhenFound() {
            Customer customer = buildCustomer(customerId, tenantId);
            CustomerResponse expectedResponse = mock(CustomerResponse.class);

            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.of(customer));
            when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

            CustomerResponse result = customerService.findById(customerId);

            assertThat(result).isEqualTo(expectedResponse);
        }

        @Test
        @DisplayName("doit lever CustomerNotFoundException si non trouve")
        void shouldThrowWhenNotFound() {
            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> customerService.findById(customerId))
                    .isInstanceOf(CustomerNotFoundException.class)
                    .hasMessageContaining(customerId.toString());
        }

        @Test
        @DisplayName("ne doit pas retourner un customer d un autre tenant")
        void shouldNotReturnCustomerFromAnotherTenant() {
            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> customerService.findById(customerId))
                    .isInstanceOf(CustomerNotFoundException.class);
        }
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("findAll()")
    class FindAll {

        @Test
        @DisplayName("doit paginer les resultats")
        void shouldPaginateResults() {
            List<Customer> customers = List.of(
                    buildCustomer(UUID.randomUUID(), tenantId),
                    buildCustomer(UUID.randomUUID(), tenantId)
            );
            Page<Customer> page = new PageImpl<>(customers, PageRequest.of(0, 20), 2);

            when(customerRepository.findAllByTenantId(eq(tenantId), any(Pageable.class)))
                    .thenReturn(page);
            when(customerMapper.toSummaryList(customers))
                    .thenReturn(List.of(mock(CustomerSummary.class), mock(CustomerSummary.class)));

            PageResponse<CustomerSummary> result = customerService.findAll(0, 20, null);

            assertThat(result.content()).hasSize(2);
            assertThat(result.totalElements()).isEqualTo(2);
            assertThat(result.page()).isZero();
        }

        @Test
        @DisplayName("doit utiliser searchByTenantId quand un terme de recherche est fourni")
        void shouldSearchWhenTermProvided() {
            Page<Customer> page = new PageImpl<>(List.of());

            when(customerRepository.searchByTenantId(eq(tenantId), eq("acme"), any(Pageable.class)))
                    .thenReturn(page);
            when(customerMapper.toSummaryList(any())).thenReturn(List.of());

            customerService.findAll(0, 20, "acme");

            verify(customerRepository).searchByTenantId(eq(tenantId), eq("acme"), any());
            verify(customerRepository, never()).findAllByTenantId(any(), any());
        }
    }

    // ─── update ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("doit mettre a jour et retourner le customer")
        void shouldUpdateAndReturnCustomer() {
            Customer customer = buildCustomer(customerId, tenantId);
            UpdateCustomerRequest request = new UpdateCustomerRequest(
                    "Acme Updated", "new@test.com", null, null, null, null, null, null, null
            );
            CustomerResponse expectedResponse = mock(CustomerResponse.class);

            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.of(customer));
            when(customerRepository.save(customer)).thenReturn(customer);
            when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

            CustomerResponse result = customerService.update(customerId, request);

            verify(customerMapper).updateEntity(request, customer);
            assertThat(result).isEqualTo(expectedResponse);
        }

        @Test
        @DisplayName("doit lever une exception si le customer n existe pas")
        void shouldThrowWhenNotFound() {
            UpdateCustomerRequest request = new UpdateCustomerRequest(
                    "X", null, null, null, null, null, null, null, null
            );
            when(customerRepository.findByIdAndTenantId(customerId, tenantId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> customerService.update(customerId, request))
                    .isInstanceOf(CustomerNotFoundException.class);

            verify(customerRepository, never()).save(any());
        }
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("doit supprimer le customer")
        void shouldDeleteCustomer() {
            when(customerRepository.existsByIdAndTenantId(customerId, tenantId)).thenReturn(true);

            customerService.delete(customerId);

            verify(customerRepository).deleteByIdAndTenantId(customerId, tenantId);
        }

        @Test
        @DisplayName("doit lever une exception si non trouve — sans appeler delete")
        void shouldThrowAndNotDeleteWhenNotFound() {
            when(customerRepository.existsByIdAndTenantId(customerId, tenantId)).thenReturn(false);

            assertThatThrownBy(() -> customerService.delete(customerId))
                    .isInstanceOf(CustomerNotFoundException.class);

            verify(customerRepository, never()).deleteByIdAndTenantId(any(), any());
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private CreateCustomerRequest buildCreateRequest(String name, String email) {
        return new CreateCustomerRequest(name, email, null, null, null, null, null, null, null, null);
    }

    private Customer buildCustomer(UUID id, UUID tenantId) {
        Customer customer = new Customer();
        customer.setId(id);
        customer.setTenantId(tenantId);
        customer.setName("Acme Corp");
        customer.setEmail("acme@test.com");
        return customer;
    }
}