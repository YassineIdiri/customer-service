package com.saas.customer.mapper;

import com.saas.customer.entity.Customer;
import com.saas.customer.dto.CustomerDTOs.*;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring",
        uses = ContactMapper.class,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CustomerMapper {

    // Tous les champs ont le meme nom entre Customer et CustomerResponse
    // MapStruct les mappe automatiquement
    // contacts List<Contact> -> List<ContactResponse> delegue a ContactMapper via uses=
    CustomerResponse toResponse(Customer customer);

    @Mapping(target = "contactCount", expression = "java(customer.getContacts().size())")
    CustomerSummary toSummary(Customer customer);

    List<CustomerSummary> toSummaryList(List<Customer> customers);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "contacts",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Customer toEntity(CreateCustomerRequest request);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "contacts",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(UpdateCustomerRequest request, @MappingTarget Customer customer);
}