package com.saas.customer.service;

import com.saas.customer.config.TenantContext;
import com.saas.customer.entity.Customer;
import com.saas.customer.dto.CustomerDTOs.*;
import com.saas.customer.exception.CustomerNotFoundException;
import com.saas.customer.mapper.CustomerMapper;
import com.saas.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper     mapper;

    // ContactRepository retire — les contacts sont geres exclusivement par ContactService

    // --- create ---------------------------------------------------------------

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        UUID tenantId = TenantContext.getTenantId();

        Customer customer = mapper.toEntity(request);
        customer.setTenantId(tenantId);

        // Les contacts ne sont pas crees ici
        // Utiliser POST /api/customers/{id}/contacts via ContactService

        Customer saved = customerRepository.save(customer);
        log.info("Customer created — tenantId: {}, customerId: {}", tenantId, saved.getId());

        return mapper.toResponse(saved);
    }

    // --- findAll --------------------------------------------------------------

    public PageResponse<CustomerSummary> findAll(int page, int size, String search) {
        UUID tenantId = TenantContext.getTenantId();
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());

        Page<Customer> result = StringUtils.hasText(search)
                ? customerRepository.searchByTenantId(tenantId, search, pageable)
                : customerRepository.findAllByTenantId(tenantId, pageable);

        List<CustomerSummary> summaries = mapper.toSummaryList(result.getContent());

        return new PageResponse<>(
                summaries,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
    }

    // --- findById -------------------------------------------------------------

    public CustomerResponse findById(UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        return mapper.toResponse(getCustomerOrThrow(id, tenantId));
    }

    // --- update ---------------------------------------------------------------

    @Transactional
    public CustomerResponse update(UUID id, UpdateCustomerRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = getCustomerOrThrow(id, tenantId);

        mapper.updateEntity(request, customer);

        Customer saved = customerRepository.save(customer);
        log.info("Customer updated — tenantId: {}, customerId: {}", tenantId, id);

        return mapper.toResponse(saved);
    }

    // --- delete ---------------------------------------------------------------

    @Transactional
    public void delete(UUID id) {
        UUID tenantId = TenantContext.getTenantId();

        if (!customerRepository.existsByIdAndTenantId(id, tenantId)) {
            throw new CustomerNotFoundException(id.toString());
        }

        customerRepository.deleteByIdAndTenantId(id, tenantId);
        log.info("Customer deleted — tenantId: {}, customerId: {}", tenantId, id);
    }

    // --- helpers --------------------------------------------------------------

    private Customer getCustomerOrThrow(UUID id, UUID tenantId) {
        return customerRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new CustomerNotFoundException(id.toString()));
    }
}