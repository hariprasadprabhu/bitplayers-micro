package com.auction.auctionsvc.controller;

import com.auction.auctionsvc.dto.request.*;
import com.auction.auctionsvc.dto.response.AuctionPlayerResponse;
import com.auction.auctionsvc.service.AuctionPlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auction-players")
@RequiredArgsConstructor
public class AuctionPlayerController {

    private final AuctionPlayerService service;

    /** Public: view auction pool for a tournament */
    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<AuctionPlayerResponse>> getAll(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(service.getAllByTournament(tournamentId));
    }

    /** Admin: get single auction player */
    @GetMapping("/{id}")
    public ResponseEntity<AuctionPlayerResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    /** Admin: manually add player to auction pool (no prior registration) */
    @PostMapping("/tournament/{tournamentId}")
    public ResponseEntity<AuctionPlayerResponse> create(@PathVariable Long tournamentId,
                                                         @RequestBody AuctionPlayerRequest req) {
        return ResponseEntity.ok(service.create(tournamentId, req));
    }

    /** Admin: update auction player details */
    @PutMapping("/{id}")
    public ResponseEntity<AuctionPlayerResponse> update(@PathVariable Long id,
                                                         @RequestBody AuctionPlayerRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    /** Admin: delete auction player */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(Map.of("message", "Auction player deleted"));
    }

    /**
     * Admin: SELL a player to a team.
     * Triggers Choreography Saga: validates purse via Feign → saves locally → publishes Kafka event.
     */
    @PostMapping("/{id}/sell")
    public ResponseEntity<AuctionPlayerResponse> sell(@PathVariable Long id,
                                                       @RequestBody SellPlayerRequest req) {
        return ResponseEntity.ok(service.sell(id, req));
    }

    /** Admin: mark a player UNSOLD (with purse refund via Kafka) */
    @PostMapping("/{id}/unsold")
    public ResponseEntity<Map<String, Object>> markUnsold(@PathVariable Long id) {
        return ResponseEntity.ok(service.markUnsold(id));
    }

    /** Admin: requeue all UNSOLD players back to UPCOMING */
    @PostMapping("/tournament/{tournamentId}/requeue-unsold")
    public ResponseEntity<Map<String, Object>> requeueUnsold(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(service.requeueUnsold(tournamentId));
    }

    /** Admin: reset specific auction players back to UPCOMING */
    @PostMapping("/tournament/{tournamentId}/reset")
    public ResponseEntity<Map<String, Object>> resetPlayers(@PathVariable Long tournamentId,
                                                             @RequestBody ResetAuctionPlayersRequest req) {
        return ResponseEntity.ok(service.resetPlayers(tournamentId, req.getPlayerIds()));
    }

    /** Admin: RESET ENTIRE AUCTION for a tournament */
    @PostMapping("/tournament/{tournamentId}/reset-all")
    public ResponseEntity<Map<String, Object>> resetAll(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(service.resetEntireAuction(tournamentId));
    }
}

