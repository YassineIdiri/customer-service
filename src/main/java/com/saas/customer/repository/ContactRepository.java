package com.saas.customer.repository;

import com.saas.customer.entity.Contact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ContactRepository extends JpaRepository<Contact, UUID> {

    // Tous les contacts d'un client (scopé tenant)
    List<Contact> findAllByCustomer_IdAndTenantId(UUID customerId, UUID tenantId);

    // Un contact précis — vérifie que le customer ET le tenant correspondent
    Optional<Contact> findByIdAndCustomer_IdAndTenantId(UUID id, UUID customerId, UUID tenantId);

    // Existe dans ce tenant ?
    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    // Y a-t-il déjà un contact principal sur ce customer ?
    // Le champ Java s'appelle 'primary' (pas 'isPrimary') → Spring Data dérive 'PrimaryTrue'
    boolean existsByCustomer_IdAndTenantIdAndPrimaryTrue(UUID customerId, UUID tenantId);

    // Dé-promouvoir tous les contacts primaires d'un customer avant d'en promouvoir un autre
    // JPQL utilise le nom du champ Java 'primary', pas le nom de la colonne 'is_primary'
    @Modifying
    @Query("UPDATE Contact c SET c.primary = false WHERE c.customer.id = :customerId AND c.tenantId = :tenantId")
    void resetPrimaryForCustomer(@Param("customerId") UUID customerId, @Param("tenantId") UUID tenantId);

    // Nombre de contacts pour un customer
    long countByCustomer_IdAndTenantId(UUID customerId, UUID tenantId);
}