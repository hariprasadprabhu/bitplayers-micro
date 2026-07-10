package com.auction.tournament.controller;

import com.auction.tournament.dto.request.RegistrationConfigRequest;
import com.auction.tournament.dto.request.TournamentRequest;
import com.auction.tournament.dto.response.TournamentResponse;
import com.auction.tournament.service.TournamentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;

    @GetMapping
    public ResponseEntity<List<TournamentResponse>> getAll(Principal principal) {
        return ResponseEntity.ok(tournamentService.getAll(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TournamentResponse> getById(@PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(tournamentService.getById(id, principal.getName()));
    }

    @GetMapping("/public/{id}")
    public ResponseEntity<TournamentResponse> getPublic(@PathVariable Long id) {
        return ResponseEntity.ok(tournamentService.getPublicDetails(id));
    }

    @PostMapping
    public ResponseEntity<TournamentResponse> create(@RequestBody TournamentRequest req, Principal principal) {
        return ResponseEntity.ok(tournamentService.create(req, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TournamentResponse> update(@PathVariable Long id,
                                                      @RequestBody TournamentRequest req,
                                                      Principal principal) {
        return ResponseEntity.ok(tournamentService.update(id, req, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        tournamentService.delete(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/registration-config")
    public ResponseEntity<TournamentResponse> updateRegistrationConfig(@PathVariable Long id,
                                                                        @RequestBody RegistrationConfigRequest req,
                                                                        Principal principal) {
        return ResponseEntity.ok(tournamentService.updateRegistrationConfig(id, req, principal.getName()));
    }
}

