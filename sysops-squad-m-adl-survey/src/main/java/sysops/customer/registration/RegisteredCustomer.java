package sysops.customer.registration;

/** A customer as stored by the Customer Registration component. */
public record RegisteredCustomer(String id, String name, String city, String state, String email) {
}
