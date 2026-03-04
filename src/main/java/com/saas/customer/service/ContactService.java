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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContactService {

    private final ContactRepository  contactRepository;
    private final CustomerRepository customerRepository;
    private final ContactMapper      mapper;

    public List<ContactResponse> findAllByCustomer(UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        assertCustomerBelongsToTenant(customerId, tenantId);
        return mapper.toResponseList(contactRepository.findAllByCustomer_IdAndTenantId(customerId, tenantId));
    }

    public ContactResponse findById(UUID customerId, UUID contactId) {
        UUID tenantId = TenantContext.getTenantId();
        return mapper.toResponse(getContactOrThrow(contactId, customerId, tenantId));
    }

    @Transactional
    public ContactResponse create(UUID customerId, CreateContactRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        Customer customer = getCustomerOrThrow(customerId, tenantId);

        Contact contact = mapper.toEntity(request);
        contact.setTenantId(tenantId);

        if (request.isPrimary() != null && request.isPrimary()) {
            // Demande explicite de primary → dépromote les autres
            contactRepository.resetPrimaryForCustomer(customerId, tenantId);
            contact.setPrimary(true);
        } else {
            // Premier contact du customer → primary automatique
            boolean hasPrimary = contactRepository.existsByCustomer_IdAndTenantIdAndPrimaryTrue(customerId, tenantId);
            contact.setPrimary(!hasPrimary);
        }

        customer.addContact(contact);
        customerRepository.save(customer);

        log.info("Contact created — customerId: {}, contactId: {}, primary: {}",
                customerId, contact.getId(), contact.isPrimary());

        return mapper.toResponse(contact);
    }

    @Transactional
    public ContactResponse update(UUID customerId, UUID contactId, UpdateContactRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        Contact contact = getContactOrThrow(contactId, customerId, tenantId);
        mapper.updateEntity(request, contact);
        return mapper.toResponse(contactRepository.save(contact));
    }

    @Transactional
    public ContactResponse setPrimary(UUID customerId, UUID contactId) {
        UUID tenantId = TenantContext.getTenantId();
        Contact contact = getContactOrThrow(contactId, customerId, tenantId);

        // Idempotent — déjà primary, on ne fait rien
        if (contact.isPrimary()) {
            return mapper.toResponse(contact);
        }

        contactRepository.resetPrimaryForCustomer(customerId, tenantId);
        contact.setPrimary(true);

        log.info("Contact set as primary — customerId: {}, contactId: {}", customerId, contactId);
        return mapper.toResponse(contactRepository.save(contact));
    }

    @Transactional
    public void delete(UUID customerId, UUID contactId) {
        UUID tenantId = TenantContext.getTenantId();
        Contact contact = getContactOrThrow(contactId, customerId, tenantId);
        boolean wasPrimary = contact.isPrimary();

        contactRepository.delete(contact);

        // Si on supprime le primary → le premier restant prend le relai
        if (wasPrimary) {
            List<Contact> remaining = contactRepository.findAllByCustomer_IdAndTenantId(customerId, tenantId);
            if (!remaining.isEmpty()) {
                Contact newPrimary = remaining.get(0);
                newPrimary.setPrimary(true);
                contactRepository.save(newPrimary);
                log.info("New primary auto-assigned — contactId: {}", newPrimary.getId());
            }
        }

        log.info("Contact deleted — customerId: {}, contactId: {}", customerId, contactId);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Contact getContactOrThrow(UUID contactId, UUID customerId, UUID tenantId) {
        return contactRepository.findByIdAndCustomer_IdAndTenantId(contactId, customerId, tenantId)
                .orElseThrow(() -> new ContactNotFoundException(contactId.toString()));
    }

    private Customer getCustomerOrThrow(UUID customerId, UUID tenantId) {
        return customerRepository.findByIdAndTenantId(customerId, tenantId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId.toString()));
    }

    private void assertCustomerBelongsToTenant(UUID customerId, UUID tenantId) {
        if (!customerRepository.existsByIdAndTenantId(customerId, tenantId)) {
            throw new CustomerNotFoundException(customerId.toString());
        }
    }
}