package com.example.complaints.api;

import com.example.complaints.api.dto.ComplaintRequest;
import com.example.complaints.api.dto.ComplaintResponse;
import com.example.complaints.api.dto.ManualDecisionRequest;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService service;

    public ComplaintController(ComplaintService service) {
        this.service = service;
    }

    /** Zgłoszenie reklamacji - decyzja zapada synchronicznie. */
    @PostMapping
    public ResponseEntity<ComplaintResponse> submit(@Valid @RequestBody ComplaintRequest request) {
        ComplaintResponse response = service.submit(request);
        return ResponseEntity.created(URI.create("/api/complaints/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    public ComplaintResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** Lista reklamacji; z parametrem {@code status} służy jako kolejka do weryfikacji przez człowieka. */
    @GetMapping
    public List<ComplaintResponse> list(@RequestParam(required = false) ComplaintStatus status) {
        return service.list(status);
    }

    /** Decyzja pracownika dla reklamacji oczekującej na ręczną weryfikację. */
    @PostMapping("/{id}/decision")
    public ComplaintResponse decide(@PathVariable Long id, @Valid @RequestBody ManualDecisionRequest request) {
        return service.decideManually(id, request);
    }
}
