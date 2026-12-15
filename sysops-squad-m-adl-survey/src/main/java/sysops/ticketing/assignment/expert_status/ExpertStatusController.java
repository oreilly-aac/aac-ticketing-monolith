package sysops.ticketing.assignment.expert_status;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Expert Status component. */
@RestController
@RequestMapping("/api/experts")
public class ExpertStatusController {

    private final ExpertStatus expertStatus;

    public ExpertStatusController(ExpertStatus expertStatus) {
        this.expertStatus = expertStatus;
    }

    @GetMapping
    public List<Expert> list() {
        return expertStatus.listExperts();
    }

    @GetMapping("/{expertId}")
    public Expert get(@PathVariable long expertId) {
        return expertStatus.findExpert(expertId).orElseThrow(() -> notFound(expertId));
    }

    @PutMapping("/{expertId}/status")
    public Expert updateStatus(@PathVariable long expertId, @Valid @RequestBody ExpertStatusUpdateRequest request) {
        if (!expertStatus.updateStatus(expertId, request.status())) {
            throw notFound(expertId);
        }
        return expertStatus.findExpert(expertId).orElseThrow(() -> notFound(expertId));
    }

    private static ResponseStatusException notFound(long expertId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Expert " + expertId + " not found");
    }
}
