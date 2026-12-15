package com.banking.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class CustomerTest {

    // Checks that the full constructor stores the ID and all customer details.
    @Test
    void fullConstructorStoresAllProperties() {
        Customer customer = new Customer(12, "Ada Lovelace", "ada@example.com", "555-0101");

        assertEquals(12, customer.getId());
        assertEquals("Ada Lovelace", customer.getName());
        assertEquals("ada@example.com", customer.getEmail());
        assertEquals("555-0101", customer.getPhone());
    }

    // Checks that the default constructor leaves properties at their Java defaults.
    @Test
    void defaultConstructorLeavesPropertiesAtDefaults() {
        Customer customer = new Customer();

        assertEquals(0, customer.getId());
        assertNull(customer.getName());
        assertNull(customer.getEmail());
        assertNull(customer.getPhone());
    }

    // Checks that the constructor without an ID stores each supplied customer detail.
    @Test
    void constructorWithoutIdStoresDetails() {
        Customer customer = new Customer("Grace Hopper", "grace@example.com", "555-0102");

        assertEquals("Grace Hopper", customer.getName());
        assertEquals("grace@example.com", customer.getEmail());
        assertEquals("555-0102", customer.getPhone());
        assertEquals(0, customer.getId());
    }

    // Checks that every available customer setter updates its corresponding getter value.
    @Test
    void settersUpdateDetails() {
        Customer customer = new Customer();

        customer.setName("Katherine Johnson");
        customer.setEmail("kj@example.com");
        customer.setPhone("555-0103");

        assertEquals("Katherine Johnson", customer.getName());
        assertEquals("kj@example.com", customer.getEmail());
        assertEquals("555-0103", customer.getPhone());
    }
}
