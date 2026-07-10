package com.auction.auctionsvc.service;

import com.auction.auctionsvc.client.TeamServiceClient;
import com.auction.auctionsvc.client.TournamentServiceClient;
import com.auction.auctionsvc.dto.request.*;
import com.auction.auctionsvc.dto.response.*;
import com.auction.auctionsvc.entity.AuctionPlayer;
import com.auction.auctionsvc.enums.AuctionStatus;
import com.auction.auctionsvc.exception.ResourceNotFoundException;
import com.auction.auctionsvc.kafka.producer.AuctionEventProducer;
import com.auction.auctionsvc.repository.AuctionPlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuctionPlayerService {

    private final AuctionPlayerRepository auctionPlayerRepo;
    private final TeamServiceClient teamServiceClient;
    private final TournamentServiceClient tournamentServiceClient;
    private final AuctionEventProducer eventProducer;

    // ── List ──────────────────────────────────────────────────────────────────

    public List<AuctionPlayerResponse> getAllByTournament(Long tournamentId) {
        return auctionPlayerRepo.findByTournamentIdOrderBySortOrder(tournamentId)
                .stream().map(this::toResponse).toList();
    }

    public AuctionPlayerResponse getById(Long id) {
        return toResponse(findAuctionPlayer(id));
    }

    // ── Create (admin-created without prior registration) ────────────────────

    @Transactional
    public AuctionPlayerResponse create(Long tournamentId, AuctionPlayerRequest req) {
        int nextOrder = auctionPlayerRepo.findMaxSortOrderByTournamentId(tournamentId) + 1;
        AuctionPlayer ap = AuctionPlayer.builder()
                .playerNumber(req.getPlayerNumber()).firstName(req.getFirstName())
                .lastName(req.getLastName()).age(req.getAge()).city(req.getCity())
                .battingStyle(req.getBattingStyle()).bowlingStyle(req.getBowlingStyle())
                .role(req.getRole()).basePrice(req.getBasePrice()).photo(req.getPhoto())
                .auctionStatus(AuctionStatus.UPCOMING)
                .tournamentId(tournamentId).sortOrder(nextOrder).build();
        return toResponse(auctionPlayerRepo.save(ap));
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Transactional
    public AuctionPlayerResponse update(Long id, AuctionPlayerRequest req) {
        AuctionPlayer ap = findAuctionPlayer(id);
        ap.setPlayerNumber(req.getPlayerNumber()); ap.setFirstName(req.getFirstName());
        ap.setLastName(req.getLastName()); ap.setAge(req.getAge()); ap.setCity(req.getCity());
        ap.setBattingStyle(req.getBattingStyle()); ap.setBowlingStyle(req.getBowlingStyle());
        ap.setRole(req.getRole()); ap.setBasePrice(req.getBasePrice());
        if (req.getPhoto() != null && !req.getPhoto().isEmpty()) ap.setPhoto(req.getPhoto());
        return toResponse(auctionPlayerRepo.save(ap));
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Transactional
    public void delete(Long id) {
        AuctionPlayer ap = findAuctionPlayer(id);
        // If sold, publish unsold event so team-service refunds the purse
        if (ap.getSoldToTeamId() != null && ap.getSoldPrice() != null) {
            eventProducer.publishPlayerUnsold(ap.getId(), ap.getPlayerId(),
                    ap.getSoldToTeamId(), ap.getTournamentId(), ap.getSoldPrice());
        }
        auctionPlayerRepo.delete(ap);
    }

    // ── Sell Player — Choreography Saga Entry Point ──────────────────────────
    /**
     * SAGA STEPS:
     * 1. Validate via Feign: team purse (slots, availableForBidding, maxBid)
     * 2. Validate base price
     * 3. Save SOLD status in auction_players (local DB commit — point of no return)
     * 4. Publish AuctionPlayerSoldEvent
     *    → team-service consumes → deducts purse
     *    → player-service consumes → marks SOLD
     *
     * Compensation (if team-service fails):
     *    team-service publishes PurseDeductionFailedEvent
     *    → auction-service consumer rolls back to UPCOMING
     */
    @Transactional
    public AuctionPlayerResponse sell(Long id, SellPlayerRequest req) {
        AuctionPlayer ap = findAuctionPlayer(id);
        Long tournamentId = ap.getTournamentId();

        // Step 1: Validate via Feign (synchronous check before committing)
        TeamPurseDto teamPurse = teamServiceClient.getTeamPurse(req.getTeamId(), tournamentId);

        // Step 2: Business validations
        if (ap.getBasePrice() != null && req.getSoldPrice() < ap.getBasePrice()) {
            throw new IllegalArgumentException(
                    "Sold price must be >= base price (" + ap.getBasePrice() + ")");
        }
        if (teamPurse.getPlayersBought() >= teamPurse.getRemainingSlots() + teamPurse.getPlayersBought()) {
            throw new IllegalArgumentException("Team has reached the maximum player limit");
        }
        if (req.getSoldPrice() > teamPurse.getMaxBidPerPlayer()) {
            throw new IllegalArgumentException(
                    "Sold price (" + req.getSoldPrice() + ") exceeds max bid per player ("
                    + teamPurse.getMaxBidPerPlayer() + ")");
        }
        if (teamPurse.getAvailableForBidding() < req.getSoldPrice()) {
            throw new IllegalArgumentException(
                    "Team's available purse (" + teamPurse.getAvailableForBidding()
                    + ") is less than sold price (" + req.getSoldPrice() + ")");
        }

        // Step 3: Commit SOLD status locally
        ap.setAuctionStatus(AuctionStatus.SOLD);
        ap.setSoldToTeamId(req.getTeamId());
        ap.setSoldToTeamName(teamPurse.getTeamName());
        ap.setSoldPrice(req.getSoldPrice());
        auctionPlayerRepo.save(ap);

        // Step 4: Publish event (downstream services react asynchronously)
        eventProducer.publishPlayerSold(
                ap.getId(), ap.getPlayerId(),
                req.getTeamId(), tournamentId, req.getSoldPrice());

        return toResponse(ap);
    }

    // ── Mark Unsold ───────────────────────────────────────────────────────────

    @Transactional
    public Map<String, Object> markUnsold(Long id) {
        AuctionPlayer ap = findAuctionPlayer(id);
        Long previousTeamId = ap.getSoldToTeamId();
        Long refundAmount = ap.getSoldPrice();

        ap.setAuctionStatus(AuctionStatus.UNSOLD);
        ap.setSoldToTeamId(null);
        ap.setSoldToTeamName(null);
        ap.setSoldPrice(null);
        auctionPlayerRepo.save(ap);

        // Publish event → team-service refunds purse, player-service marks UNSOLD
        eventProducer.publishPlayerUnsold(
                ap.getId(), ap.getPlayerId(),
                previousTeamId, ap.getTournamentId(), refundAmount);

        return Map.of("id", ap.getId(), "auctionStatus", ap.getAuctionStatus().name());
    }

    // ── Requeue Unsold ────────────────────────────────────────────────────────

    @Transactional
    public Map<String, Object> requeueUnsold(Long tournamentId) {
        List<AuctionPlayer> unsold = auctionPlayerRepo
                .findByTournamentIdAndAuctionStatus(tournamentId, AuctionStatus.UNSOLD);
        unsold.forEach(ap -> ap.setAuctionStatus(AuctionStatus.UPCOMING));
        auctionPlayerRepo.saveAll(unsold);
        return Map.of("requeuedCount", unsold.size());
    }

    // ── Reset Specific Players ────────────────────────────────────────────────

    @Transactional
    public Map<String, Object> resetPlayers(Long tournamentId, List<Long> playerIds) {
        int processed = 0, skipped = 0;

        for (Long apId : playerIds) {
            AuctionPlayer ap = auctionPlayerRepo.findById(apId).orElse(null);
            if (ap == null || !ap.getTournamentId().equals(tournamentId)) { skipped++; continue; }

            Long previousTeamId = ap.getSoldToTeamId();
            Long refundAmount   = ap.getSoldPrice();

            // Publish reset event before clearing state
            eventProducer.publishPlayerReset(
                    ap.getId(), ap.getPlayerId(),
                    previousTeamId, tournamentId, refundAmount);

            ap.setAuctionStatus(AuctionStatus.UPCOMING);
            ap.setSoldToTeamId(null);
            ap.setSoldToTeamName(null);
            ap.setSoldPrice(null);
            auctionPlayerRepo.save(ap);
            processed++;
        }
        return Map.of("processedCount", processed, "skippedCount", skipped,
                "totalRequested", playerIds.size());
    }

    // ── Reset Entire Auction ─────────────────────────────────────────────────

    @Transactional
    public Map<String, Object> resetEntireAuction(Long tournamentId) {
        List<AuctionPlayer> all = auctionPlayerRepo.findByTournamentId(tournamentId);

        // Collect player IDs that need status reset
        List<Long> affectedPlayerIds = all.stream()
                .filter(ap -> ap.getPlayerId() != null)
                .filter(ap -> ap.getAuctionStatus() == AuctionStatus.SOLD
                           || ap.getAuctionStatus() == AuctionStatus.UNSOLD)
                .map(AuctionPlayer::getPlayerId)
                .collect(Collectors.toList());

        // Delete all auction player records
        auctionPlayerRepo.deleteAllByTournamentId(tournamentId);

        // Publish bulk reset event (team-service resets purses, player-service resets statuses)
        eventProducer.publishAuctionReset(tournamentId, affectedPlayerIds);

        return Map.of(
            "deletedAuctionPlayers", all.size(),
            "affectedPlayerIds", affectedPlayerIds.size()
        );
    }

    // ── Promote registered player manually to auction pool ───────────────────

    @Transactional
    public AuctionPlayerResponse promoteToAuction(Long playerId, AddToAuctionRequest req) {
        // Player info would come from player-service, but here we expect the caller
        // to supply the data via req + playerId. The auto-promotion via Kafka is the
        // primary path — this endpoint is for manual override.
        if (auctionPlayerRepo.existsByPlayerIdAndTournamentId(playerId, req.getBasePrice() != null ? playerId : playerId)) {
            throw new IllegalArgumentException("Player is already in the auction pool.");
        }
        // Note: When called manually, the tournament context must be supplied separately.
        throw new UnsupportedOperationException(
                "Use POST /api/auction-players/tournament/{id} to manually add a player, " +
                "or approve a registered player to auto-promote via Kafka.");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AuctionPlayer findAuctionPlayer(Long id) {
        return auctionPlayerRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction player not found: " + id));
    }

    public AuctionPlayerResponse toResponse(AuctionPlayer ap) {
        return AuctionPlayerResponse.builder()
                .id(ap.getId()).playerId(ap.getPlayerId())
                .playerNumber(ap.getPlayerNumber()).firstName(ap.getFirstName())
                .lastName(ap.getLastName()).age(ap.getAge()).city(ap.getCity())
                .battingStyle(ap.getBattingStyle()).bowlingStyle(ap.getBowlingStyle())
                .role(ap.getRole()).basePrice(ap.getBasePrice())
                .auctionStatus(ap.getAuctionStatus() != null ? ap.getAuctionStatus().name() : null)
                .soldToTeamId(ap.getSoldToTeamId()).soldToTeamName(ap.getSoldToTeamName())
                .soldPrice(ap.getSoldPrice()).tournamentId(ap.getTournamentId())
                .sortOrder(ap.getSortOrder()).photoUrl(ap.getPhoto()).build();
    }
}

