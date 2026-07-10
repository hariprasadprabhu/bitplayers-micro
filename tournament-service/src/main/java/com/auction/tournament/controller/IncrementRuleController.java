package com.auction.tournament.controller;

import com.auction.tournament.dto.request.IncrementRuleRequest;
import com.auction.tournament.dto.response.IncrementRuleResponse;
import com.auction.tournament.service.IncrementRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/tournaments/{tournamentId}/increment-rules")
@RequiredArgsConstructor
public class IncrementRuleController {
    private final IncrementRuleService service;

    @GetMapping
    public ResponseEntity<List<IncrementRuleResponse>> getAll(@PathVariable Long tournamentId, Principal p) {
        return ResponseEntity.ok(service.getAll(tournamentId, p.getName()));
    }

    @PostMapping
    public ResponseEntity<IncrementRuleResponse> create(@PathVariable Long tournamentId,
                                                         @RequestBody IncrementRuleRequest req, Principal p) {
        return ResponseEntity.ok(service.create(tournamentId, req, p.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<IncrementRuleResponse> update(@PathVariable Long tournamentId,
                                                         @PathVariable Long id,
                                                         @RequestBody IncrementRuleRequest req, Principal p) {
        return ResponseEntity.ok(service.update(id, req, p.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long tournamentId,
                                        @PathVariable Long id, Principal p) {
        service.delete(id, p.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping
    public ResponseEntity<List<IncrementRuleResponse>> replaceAll(@PathVariable Long tournamentId,
                                                                    @RequestBody List<IncrementRuleRequest> reqs,
                                                                    Principal p) {
        return ResponseEntity.ok(service.replaceAll(tournamentId, reqs, p.getName()));
    }
}

