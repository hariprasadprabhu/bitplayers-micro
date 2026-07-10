package com.auction.team.controller;

import com.auction.team.dto.response.TeamPurseResponse;
import com.auction.team.service.TeamPurseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/team-purse")
@RequiredArgsConstructor
public class TeamPurseController {

    private final TeamPurseService teamPurseService;

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<TeamPurseResponse>> getAllForTournament(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(teamPurseService.getAllForTournament(tournamentId));
    }

    @GetMapping("/team/{teamId}/tournament/{tournamentId}")
    public ResponseEntity<TeamPurseResponse> getPurse(@PathVariable Long teamId,
                                                       @PathVariable Long tournamentId) {
        return ResponseEntity.ok(teamPurseService.getPurse(teamId, tournamentId));
    }

    /** Internal endpoint for auction-service to validate bids */
    @GetMapping("/internal/team/{teamId}/tournament/{tournamentId}")
    public ResponseEntity<TeamPurseResponse> getForAuction(@PathVariable Long teamId,
                                                             @PathVariable Long tournamentId) {
        return ResponseEntity.ok(teamPurseService.getPurseForAuction(teamId, tournamentId));
    }
}

