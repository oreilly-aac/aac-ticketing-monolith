package com.penultimate.sysops.customer.internal;

import com.penultimate.sysops.customer.Customer;
import com.penultimate.sysops.customer.CustomerRequest;
import com.penultimate.sysops.customer.CustomerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
class CustomerController {

    private final CustomerService customers;

    CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping
    List<Customer> list() {
        return customers.list();
    }

    @GetMapping("/{id}")
    Customer get(@PathVariable String id) {
        return customers.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Customer register(@Valid @RequestBody CustomerRequest request) {
        return customers.register(request);
    }

    @PutMapping("/{id}")
    Customer update(@PathVariable String id, @Valid @RequestBody CustomerRequest request) {
        return customers.update(id, request);
    }
}
