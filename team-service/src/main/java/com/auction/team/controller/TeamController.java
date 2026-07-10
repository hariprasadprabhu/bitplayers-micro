package com.auction.team.controller;

import com.auction.team.dto.request.TeamRequest;
import com.auction.team.dto.response.TeamResponse;
import com.auction.team.service.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<TeamResponse>> getAllByTournament(@PathVariable Long tournamentId,
                                                                  Principal principal) {
        return ResponseEntity.ok(teamService.getAllByTournament(tournamentId, principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamResponse> getById(@PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(teamService.getById(id, principal.getName()));
    }

    @PostMapping("/tournament/{tournamentId}")
    public ResponseEntity<TeamResponse> create(@PathVariable Long tournamentId,
                                                @RequestBody TeamRequest req,
                                                Principal principal,
                                                @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        // userId from gateway header; fallback to 0 if not provided
        Long uid = userId != null ? userId : 0L;
        return ResponseEntity.ok(teamService.create(tournamentId, req, principal.getName(), uid));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamResponse> update(@PathVariable Long id,
                                                @RequestBody TeamRequest req,
                                                Principal principal) {
        return ResponseEntity.ok(teamService.update(id, req, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id, Principal principal) {
        teamService.delete(id, principal.getName());
        return ResponseEntity.ok(Map.of("message", "Team deleted successfully"));
    }
}

