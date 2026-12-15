package com.penultimate.sysops.ticket.internal;

import com.penultimate.sysops.ticket.CreateTicketRequest;
import com.penultimate.sysops.ticket.Ticket;
import com.penultimate.sysops.ticket.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
class TicketController {

    private final TicketService tickets;

    TicketController(TicketService tickets) {
        this.tickets = tickets;
    }

    @GetMapping
    List<Ticket> list() {
        return tickets.list();
    }

    /** The work queue: tickets waiting for an expert, oldest first. */
    @GetMapping("/queue")
    List<Ticket> queue() {
        return tickets.queue();
    }

    @GetMapping("/{id}")
    Ticket get(@PathVariable long id) {
        return tickets.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Ticket create(@Valid @RequestBody CreateTicketRequest request) {
        return tickets.create(request);
    }

    @PostMapping("/{id}/assign")
    Ticket assign(@PathVariable long id) {
        return tickets.assign(id);
    }

    @PostMapping("/{id}/complete")
    Ticket complete(@PathVariable long id) {
        return tickets.complete(id);
    }
}
