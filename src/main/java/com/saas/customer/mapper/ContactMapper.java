package com.saas.customer.mapper;

import com.saas.customer.entity.Contact;
import com.saas.customer.dto.CustomerDTOs.*;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ContactMapper {

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "fullName",   expression = "java(contact.getFullName())")
    @Mapping(target = "isPrimary",  source = "primary")   // boolean primitif 'primary' → DTO champ 'isPrimary'
    ContactResponse toResponse(Contact contact);

    List<ContactResponse> toResponseList(List<Contact> contacts);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "customer",  ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "primary",   source = "isPrimary", defaultExpression = "java(false)")
    Contact toEntity(CreateContactRequest request);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "customer",  ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "primary",   ignore = true)   // géré uniquement via PATCH /primary
    void updateEntity(UpdateContactRequest request, @MappingTarget Contact contact);
}