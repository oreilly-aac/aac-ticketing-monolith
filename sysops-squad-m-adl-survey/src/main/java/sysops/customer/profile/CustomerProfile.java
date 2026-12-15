package sysops.customer.profile;

/** A customer profile as seen by the Customer Profile component. */
public record CustomerProfile(String id, String name, String city, String state, String email) {
}
