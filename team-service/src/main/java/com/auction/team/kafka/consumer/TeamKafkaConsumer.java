package com.auction.team.kafka.consumer;

import com.auction.events.*;
import com.auction.team.service.TeamPurseService;
import com.auction.team.service.TeamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes Kafka events that affect team purse and team data.
 *
 * Topics consumed:
 *  - auction-player-sold         → deduct from purse
 *  - auction-player-unsold       → refund to purse
 *  - auction-player-reset        → refund to purse (if was sold)
 *  - auction-reset               → reset all purses for tournament
 *  - tournament-settings-updated → recalculate all purses
 *  - tournament-deleted          → delete all teams + purses
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TeamKafkaConsumer {

    private final TeamPurseService teamPurseService;
    private final TeamService teamService;

    @KafkaListener(topics = "auction-player-sold",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onPlayerSold(AuctionPlayerSoldEvent event) {
        log.info("Received AuctionPlayerSoldEvent: auctionPlayerId={} teamId={} soldPrice={}",
                event.getAuctionPlayerId(), event.getTeamId(), event.getSoldPrice());
        try {
            // We need basePrice from tournament — fetch it via stored purse or default
            teamPurseService.deductOnPlayerSold(
                    event.getTeamId(), event.getTournamentId(), event.getSoldPrice(), null);
        } catch (Exception e) {
            log.error("Failed to deduct purse for AuctionPlayerSoldEvent sagaId={}: {}",
                    event.getSagaId(), e.getMessage());
            // TODO: publish PurseDeductionFailedEvent for compensation saga
        }
    }

    @KafkaListener(topics = "auction-player-unsold",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onPlayerUnsold(AuctionPlayerUnsoldEvent event) {
        log.info("Received AuctionPlayerUnsoldEvent: auctionPlayerId={} refundAmount={}",
                event.getAuctionPlayerId(), event.getRefundAmount());
        if (event.getPreviousTeamId() != null && event.getRefundAmount() != null
                && event.getRefundAmount() > 0) {
            teamPurseService.refundOnPlayerUnsold(
                    event.getPreviousTeamId(), event.getTournamentId(), event.getRefundAmount(), null);
        }
    }

    @KafkaListener(topics = "auction-player-reset",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onPlayerReset(AuctionPlayerResetEvent event) {
        log.info("Received AuctionPlayerResetEvent: auctionPlayerId={}", event.getAuctionPlayerId());
        if (event.getPreviousTeamId() != null && event.getRefundAmount() != null
                && event.getRefundAmount() > 0) {
            teamPurseService.refundOnPlayerUnsold(
                    event.getPreviousTeamId(), event.getTournamentId(), event.getRefundAmount(), null);
        }
    }

    @KafkaListener(topics = "auction-reset",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onAuctionReset(AuctionResetEvent event) {
        log.info("Received AuctionResetEvent for tournamentId={}", event.getTournamentId());
        // Reset all team purses — settings will come from tournament-settings-updated or a fresh fetch
        // For now we reset purses using 0-sold state and current initial values
        teamPurseService.resetAllPursesForTournament(event.getTournamentId(), null, null, null);
    }

    @KafkaListener(topics = "tournament-settings-updated",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onTournamentSettingsUpdated(TournamentSettingsUpdatedEvent event) {
        log.info("Received TournamentSettingsUpdatedEvent tournamentId={} auctionResetRequired={}",
                event.getTournamentId(), event.isAuctionResetRequired());
        if (event.isAuctionResetRequired()) {
            teamPurseService.resetAllPursesForTournament(
                    event.getTournamentId(),
                    event.getPurseAmount(),
                    event.getPlayersPerTeam(),
                    event.getBasePrice());
        } else {
            teamPurseService.recalculateAllPurses(
                    event.getTournamentId(),
                    event.getPurseAmount(),
                    event.getPlayersPerTeam(),
                    event.getBasePrice());
        }
    }

    @KafkaListener(topics = "tournament-deleted",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    public void onTournamentDeleted(TournamentDeletedEvent event) {
        log.info("Received TournamentDeletedEvent for tournamentId={}", event.getTournamentId());
        teamService.deleteAllForTournament(event.getTournamentId());
    }
}

