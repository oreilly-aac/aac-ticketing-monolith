package com.penultimate.sysops.customer;

import java.util.List;

/** Public API of the customer module. */
public interface CustomerService {

    /** Registers a new customer and returns it with a freshly generated short id. */
    Customer register(CustomerRequest request);

    /** Updates the profile of an existing customer. */
    Customer update(String id, CustomerRequest request);

    /** Returns the customer or throws {@link com.penultimate.sysops.shared.NotFoundException}. */
    Customer get(String id);

    /** All customers, newest first. */
    List<Customer> list();
}
