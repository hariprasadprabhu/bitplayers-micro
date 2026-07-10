package com.auction.player.controller;

import com.auction.player.dto.request.PlayerRegisterRequest;
import com.auction.player.dto.response.PlayerResponse;
import com.auction.player.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {

    private final PlayerService playerService;

    /** Public self-registration */
    @PostMapping("/register/{tournamentId}")
    public ResponseEntity<PlayerResponse> register(@PathVariable Long tournamentId,
                                                    @RequestBody PlayerRegisterRequest req) {
        return ResponseEntity.ok(playerService.register(tournamentId, req));
    }

    /** Admin: list players for a tournament */
    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<PlayerResponse>> getAllByTournament(@PathVariable Long tournamentId,
                                                                    @RequestParam(required = false) String status) {
        return ResponseEntity.ok(playerService.getAllByTournament(tournamentId, status));
    }

    /** Admin: get single player */
    @GetMapping("/{id}")
    public ResponseEntity<PlayerResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getById(id));
    }

    /** Admin: bulk register */
    @PostMapping("/tournament/{tournamentId}/bulk")
    public ResponseEntity<List<PlayerResponse>> bulkRegister(@PathVariable Long tournamentId,
                                                              @RequestBody List<PlayerRegisterRequest> reqs) {
        return ResponseEntity.ok(playerService.bulkRegister(tournamentId, reqs));
    }

    /** Admin: update player */
    @PutMapping("/{id}")
    public ResponseEntity<PlayerResponse> update(@PathVariable Long id,
                                                  @RequestBody PlayerRegisterRequest req) {
        return ResponseEntity.ok(playerService.update(id, req));
    }

    /** Admin: delete player */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        playerService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Player deleted"));
    }

    /** Admin: approve player */
    @PatchMapping("/{id}/approve")
    public ResponseEntity<PlayerResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.approve(id));
    }

    /** Admin: reject player */
    @PatchMapping("/{id}/reject")
    public ResponseEntity<PlayerResponse> reject(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.reject(id));
    }

    /** Admin: bulk approve */
    @PostMapping("/bulk-approve")
    public ResponseEntity<List<PlayerResponse>> bulkApprove(@RequestBody List<Long> ids) {
        return ResponseEntity.ok(playerService.bulkApprove(ids));
    }

    /** Admin: bulk reject */
    @PostMapping("/bulk-reject")
    public ResponseEntity<List<PlayerResponse>> bulkReject(@RequestBody List<Long> ids) {
        return ResponseEntity.ok(playerService.bulkReject(ids));
    }

    /** Internal endpoint for auction-service */
    @GetMapping("/internal/{id}")
    public ResponseEntity<PlayerResponse> getInternal(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getPlayerInternal(id));
    }
}

