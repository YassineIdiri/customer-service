package com.saas.customer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "contacts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Relation vers le customer parent
    // LAZY = on ne charge pas le customer à chaque fois qu'on charge un contact
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // Dupliqué depuis le customer pour éviter une jointure sur chaque query tenant
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    private String email;
    private String phone;

    // Rôle dans l'entreprise ex: "Directeur Financier", "RH"
    private String role;

    // On utilise 'boolean' primitif (pas Boolean) pour éviter le problème
    // de nommage Lombok — Lombok génère isPrimary() au lieu de getIsPrimary()
    // ce qui est la convention Java correcte pour les booléens
    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private boolean primary = false;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Méthode utilitaire utilisée dans ContactMapper
    public String getFullName() {
        return firstName + " " + lastName;
    }
}