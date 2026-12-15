package sysops.customer.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for registering a new customer. */
public record CustomerRegistrationRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 80) String city,
        @NotBlank @Size(max = 40) String state,
        @NotBlank @Email @Size(max = 200) String email) {
}
