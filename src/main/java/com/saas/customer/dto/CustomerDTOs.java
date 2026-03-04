package com.saas.customer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class CustomerDTOs {

    // ─── Requests ────────────────────────────────────────────────────────────

    public record CreateCustomerRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 255)
            String name,

            @Email(message = "Invalid email format")
            String email,

            String phone,
            String address,
            String city,
            String zipCode,
            String country,

            @Size(max = 20)
            String siret,

            String notes,

            @Valid
            List<CreateContactRequest> contacts
    ) {}

    public record UpdateCustomerRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 255)
            String name,

            @Email
            String email,

            String phone,
            String address,
            String city,
            String zipCode,
            String country,
            String siret,
            String notes
    ) {}

    public record CreateContactRequest(
            @NotBlank(message = "First name is required")
            String firstName,

            @NotBlank(message = "Last name is required")
            String lastName,

            @Email
            String email,

            String phone,
            String role,
            Boolean isPrimary
    ) {}

    public record UpdateContactRequest(
            @NotBlank(message = "First name is required")
            String firstName,

            @NotBlank(message = "Last name is required")
            String lastName,

            @Email
            String email,

            String phone,
            String role
    ) {}

    // ─── Responses ───────────────────────────────────────────────────────────

    public record CustomerResponse(
            UUID id,
            String name,
            String email,
            String phone,
            String address,
            String city,
            String zipCode,
            String country,
            String siret,
            String notes,
            List<ContactResponse> contacts,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    // Vue allégée pour les listes
    public record CustomerSummary(
            UUID id,
            String name,
            String email,
            String phone,
            String city,
            int contactCount,
            LocalDateTime createdAt
    ) {}

    public record ContactResponse(
            UUID id,
            UUID customerId,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            String role,
            Boolean isPrimary,
            LocalDateTime createdAt
    ) {}

    // ─── Pagination ──────────────────────────────────────────────────────────

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last
    ) {}
}