package com.auction.tournament.controller;

import com.auction.tournament.dto.request.SponsorRequest;
import com.auction.tournament.dto.response.SponsorResponse;
import com.auction.tournament.service.SponsorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/tournaments/{tournamentId}/sponsors")
@RequiredArgsConstructor
public class SponsorController {
    private final SponsorService service;

    @GetMapping
    public ResponseEntity<List<SponsorResponse>> getAll(@PathVariable Long tournamentId, Principal p) {
        return ResponseEntity.ok(service.getAll(tournamentId, p.getName()));
    }

    @PostMapping
    public ResponseEntity<SponsorResponse> create(@PathVariable Long tournamentId,
                                                   @RequestBody SponsorRequest req, Principal p) {
        return ResponseEntity.ok(service.create(tournamentId, req, p.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SponsorResponse> update(@PathVariable Long tournamentId,
                                                   @PathVariable Long id,
                                                   @RequestBody SponsorRequest req, Principal p) {
        return ResponseEntity.ok(service.update(id, req, p.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long tournamentId,
                                        @PathVariable Long id, Principal p) {
        service.delete(id, p.getName());
        return ResponseEntity.noContent().build();
    }
}

