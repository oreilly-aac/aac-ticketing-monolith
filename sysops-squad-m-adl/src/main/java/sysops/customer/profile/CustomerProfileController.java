package sysops.customer.profile;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Customer Profile component. */
@RestController
@RequestMapping("/api/customers/{customerId}")
public class CustomerProfileController {

    private final CustomerProfileService service;

    public CustomerProfileController(CustomerProfileService service) {
        this.service = service;
    }

    @GetMapping
    public CustomerProfile get(@PathVariable String customerId) {
        return service.findProfile(customerId).orElseThrow(() -> notFound(customerId));
    }

    @PutMapping
    public CustomerProfile update(@PathVariable String customerId, @Valid @RequestBody CustomerProfileUpdate update) {
        return service.updateProfile(customerId, update).orElseThrow(() -> notFound(customerId));
    }

    private static ResponseStatusException notFound(String customerId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer " + customerId + " not found");
    }
}
