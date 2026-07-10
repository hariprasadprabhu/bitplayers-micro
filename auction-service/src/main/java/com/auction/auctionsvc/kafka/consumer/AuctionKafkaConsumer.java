package com.auction.auctionsvc.kafka.consumer;

import com.auction.auctionsvc.entity.AuctionPlayer;
import com.auction.auctionsvc.enums.AuctionStatus;
import com.auction.auctionsvc.repository.AuctionPlayerRepository;
import com.auction.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consumes events from other services that affect the auction pool.
 *
 * Topics consumed:
 *  - player-approved              → auto-add player to auction pool
 *  - player-rejected              → remove player from auction pool (if present)
 *  - player-deleted               → remove player from pool + purse rollback handled by team-service
 *  - tournament-settings-updated  → update base prices on UPCOMING players
 *  - tournament-deleted           → delete all auction players for the tournament
 *  - team-deleted                 → null out soldToTeamId for players sold to deleted team
 *  - purse-deduction-failed       → compensation: rollback SOLD → UPCOMING
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuctionKafkaConsumer {

    private final AuctionPlayerRepository auctionPlayerRepo;

    @KafkaListener(topics = "player-approved",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerApproved(PlayerApprovedEvent event) {
        log.info("Received PlayerApprovedEvent playerId={} tournamentId={}", event.getPlayerId(), event.getTournamentId());

        // Idempotent: skip if already in pool
        if (auctionPlayerRepo.existsByPlayerIdAndTournamentId(event.getPlayerId(), event.getTournamentId())) {
            log.info("Player {} already in auction pool — skipping", event.getPlayerId());
            return;
        }

        int nextOrder = auctionPlayerRepo.findMaxSortOrderByTournamentId(event.getTournamentId()) + 1;

        AuctionPlayer ap = AuctionPlayer.builder()
                .playerId(event.getPlayerId())
                .playerNumber(event.getPlayerNumber())
                .firstName(event.getFirstName())
                .lastName(event.getLastName())
                .role(event.getRole())
                .basePrice(event.getBasePrice())
                .photo(event.getPhoto())
                .auctionStatus(AuctionStatus.UPCOMING)
                .tournamentId(event.getTournamentId())
                .sortOrder(nextOrder)
                .build();
        auctionPlayerRepo.save(ap);
        log.info("Auto-promoted playerId={} to auction pool", event.getPlayerId());
    }

    @KafkaListener(topics = "player-rejected",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerRejected(PlayerRejectedEvent event) {
        log.info("Received PlayerRejectedEvent playerId={}", event.getPlayerId());
        auctionPlayerRepo.deleteByPlayerId(event.getPlayerId());
    }

    @KafkaListener(topics = "player-deleted",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerDeleted(PlayerDeletedEvent event) {
        log.info("Received PlayerDeletedEvent playerId={}", event.getPlayerId());
        // team-service will handle the purse refund via auction-player-unsold
        // We just remove the auction player records
        List<AuctionPlayer> linked = auctionPlayerRepo.findByPlayerId(event.getPlayerId());
        for (AuctionPlayer ap : linked) {
            // If was sold, note that team-service needs to receive a refund event
            // This is handled differently: we simply delete and the team's purse was already
            // updated synchronously when this record was created
            log.info("Removing auction player id={} (sold={}) due to player deletion",
                    ap.getId(), ap.getSoldToTeamId() != null);
        }
        auctionPlayerRepo.deleteByPlayerId(event.getPlayerId());
    }

    @KafkaListener(topics = "tournament-settings-updated",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onTournamentSettingsUpdated(TournamentSettingsUpdatedEvent event) {
        log.info("Received TournamentSettingsUpdatedEvent tournamentId={} auctionResetRequired={}",
                event.getTournamentId(), event.isAuctionResetRequired());

        if (event.isAuctionResetRequired()) {
            // When auction-critical settings change, delete and re-create upcoming players
            // The full reset is triggered by the service layer via auction-reset event
            // Here we just update base prices on UPCOMING players
        }

        if (event.getBasePrice() != null) {
            List<AuctionPlayer> upcoming = auctionPlayerRepo
                    .findByTournamentIdAndAuctionStatus(event.getTournamentId(), AuctionStatus.UPCOMING);
            upcoming.forEach(ap -> ap.setBasePrice(event.getBasePrice()));
            auctionPlayerRepo.saveAll(upcoming);
            log.info("Updated base prices for {} UPCOMING auction players in tournamentId={}",
                    upcoming.size(), event.getTournamentId());
        }
    }

    @KafkaListener(topics = "tournament-deleted",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onTournamentDeleted(TournamentDeletedEvent event) {
        log.info("Received TournamentDeletedEvent tournamentId={}", event.getTournamentId());
        auctionPlayerRepo.deleteAllByTournamentId(event.getTournamentId());
    }

    @KafkaListener(topics = "team-deleted",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onTeamDeleted(TeamDeletedEvent event) {
        log.info("Received TeamDeletedEvent teamId={}", event.getTeamId());
        // Null out soldToTeamId for any auction player sold to this team
        // The team is deleted so we can't show the team info anymore
        List<AuctionPlayer> soldToTeam = auctionPlayerRepo.findByTournamentId(event.getTournamentId())
                .stream()
                .filter(ap -> event.getTeamId().equals(ap.getSoldToTeamId()))
                .toList();
        soldToTeam.forEach(ap -> {
            ap.setSoldToTeamId(null);
            ap.setSoldToTeamName(null);
        });
        auctionPlayerRepo.saveAll(soldToTeam);
    }

    @KafkaListener(topics = "purse-deduction-failed",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPurseDeductionFailed(PurseDeductionFailedEvent event) {
        log.warn("Received PurseDeductionFailedEvent sagaId={} — rolling back sale for auctionPlayerId={}",
                event.getSagaId(), event.getAuctionPlayerId());
        // Compensation: roll back the SOLD status to UPCOMING
        auctionPlayerRepo.findById(event.getAuctionPlayerId()).ifPresent(ap -> {
            ap.setAuctionStatus(AuctionStatus.UPCOMING);
            ap.setSoldToTeamId(null);
            ap.setSoldToTeamName(null);
            ap.setSoldPrice(null);
            auctionPlayerRepo.save(ap);
            log.info("Rolled back auctionPlayerId={} to UPCOMING due to purse deduction failure", ap.getId());
        });
    }
}

