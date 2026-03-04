package com.saas.customer.exception;

public class ContactNotFoundException extends RuntimeException {
    public ContactNotFoundException(String id) {
        super("Contact not found: " + id);
    }
}