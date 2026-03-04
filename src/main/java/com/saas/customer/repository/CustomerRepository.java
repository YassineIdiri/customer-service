package com.saas.customer.repository;

import com.saas.customer.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    // Toutes les queries sont scopées au tenant — jamais de fuite cross-tenant

    Optional<Customer> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    void deleteByIdAndTenantId(UUID id, UUID tenantId);

    Page<Customer> findAllByTenantId(UUID tenantId, Pageable pageable);

    // Recherche par nom, email, ville — insensible à la casse
    @Query("""
        SELECT c FROM Customer c
        WHERE c.tenantId = :tenantId
        AND (
            LOWER(c.name)  LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(c.city)  LIKE LOWER(CONCAT('%', :search, '%'))
        )
    """)
    Page<Customer> searchByTenantId(
            @Param("tenantId") UUID tenantId,
            @Param("search") String search,
            Pageable pageable
    );

    long countByTenantId(UUID tenantId);

    boolean existsByEmailAndTenantId(String email, UUID tenantId);
}