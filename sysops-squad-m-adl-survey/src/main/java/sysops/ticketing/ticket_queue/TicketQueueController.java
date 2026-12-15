package sysops.ticketing.ticket_queue;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import sysops.ticketing.assignment.assign_expert.TicketAssignmentResult;

/** REST API of the Ticket Queue component: inspect the queue and dispatch tickets for assignment. */
@RestController
@RequestMapping("/api")
public class TicketQueueController {

    private final TicketQueue ticketQueue;

    public TicketQueueController(TicketQueue ticketQueue) {
        this.ticketQueue = ticketQueue;
    }

    @GetMapping("/queue")
    public List<QueuedTicket> queue() {
        return ticketQueue.listQueue();
    }

    /** Assigns one queued ticket. 200 when assigned, 409 when no expert is available. */
    @PostMapping("/tickets/{ticketId}/assign")
    public ResponseEntity<TicketAssignmentResult> assign(@PathVariable long ticketId) {
        TicketAssignmentResult result = ticketQueue.dispatch(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ticket " + ticketId + " is not on the work queue"));
        return ResponseEntity.status(result.assigned() ? HttpStatus.OK : HttpStatus.CONFLICT).body(result);
    }

    /** Attempts to assign every queued ticket. */
    @PostMapping("/queue/dispatch")
    public List<TicketAssignmentResult> dispatchAll() {
        return ticketQueue.dispatchAll();
    }
}
