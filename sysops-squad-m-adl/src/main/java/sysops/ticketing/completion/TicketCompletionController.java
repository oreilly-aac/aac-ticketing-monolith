package sysops.ticketing.completion;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Ticket Completion component. */
@RestController
public class TicketCompletionController {

    private final TicketCompletion ticketCompletion;

    public TicketCompletionController(TicketCompletion ticketCompletion) {
        this.ticketCompletion = ticketCompletion;
    }

    @PostMapping("/api/tickets/{ticketId}/complete")
    public CompletedTicket complete(@PathVariable long ticketId) {
        try {
            return ticketCompletion.complete(ticketId);
        } catch (TicketCompletionException e) {
            throw new ResponseStatusException(e.isNotFound() ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT,
                    e.getMessage(), e);
        }
    }
}
