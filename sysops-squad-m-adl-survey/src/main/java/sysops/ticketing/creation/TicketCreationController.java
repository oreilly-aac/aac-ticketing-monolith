package sysops.ticketing.creation;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Ticket Creation component. */
@RestController
@RequestMapping("/api/tickets")
public class TicketCreationController {

    private final TicketCreationService service;

    public TicketCreationController(TicketCreationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket create(@Valid @RequestBody CreateTicketRequest request) {
        return service.createTicket(request).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Customer " + request.customerId() + " not found"));
    }

    @GetMapping
    public List<Ticket> list() {
        return service.listTickets();
    }

    @GetMapping("/{ticketId}")
    public Ticket get(@PathVariable long ticketId) {
        return service.findTicket(ticketId).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Ticket " + ticketId + " not found"));
    }
}
