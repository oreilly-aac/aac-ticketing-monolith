package com.penultimate.sysops.expert.internal;

import com.penultimate.sysops.expert.Expert;
import com.penultimate.sysops.expert.ExpertService;
import com.penultimate.sysops.expert.ExpertStatusRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/experts")
class ExpertController {

    private final ExpertService experts;

    ExpertController(ExpertService experts) {
        this.experts = experts;
    }

    @GetMapping
    List<Expert> list() {
        return experts.list();
    }

    @GetMapping("/{id}")
    Expert get(@PathVariable long id) {
        return experts.get(id);
    }

    @PutMapping("/{id}/status")
    Expert updateStatus(@PathVariable long id, @Valid @RequestBody ExpertStatusRequest request) {
        return experts.updateStatus(id, request.status());
    }
}
