package sysops.customer.registration;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST API of the Customer Registration component. */
@RestController
@RequestMapping("/api/customers")
public class CustomerRegistrationController {

    private final CustomerRegistrationService service;

    public CustomerRegistrationController(CustomerRegistrationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredCustomer register(@Valid @RequestBody CustomerRegistrationRequest request) {
        return service.register(request);
    }

    @GetMapping
    public List<RegisteredCustomer> list() {
        return service.listCustomers();
    }
}
