package com.auction.player.kafka.consumer;

import com.auction.events.*;
import com.auction.player.enums.PlayerStatus;
import com.auction.player.repository.PlayerRepository;
import com.auction.player.service.PlayerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consumes events from auction-service and tournament-service that affect player status.
 *
 * Topics consumed:
 *  - auction-player-sold   → mark player SOLD
 *  - auction-player-unsold → mark player UNSOLD
 *  - auction-player-reset  → mark player APPROVED (reset from SOLD/UNSOLD)
 *  - auction-reset         → bulk reset players to APPROVED
 *  - tournament-deleted    → delete all players in tournament
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PlayerKafkaConsumer {

    private final PlayerRepository playerRepository;
    private final PlayerService playerService;

    @KafkaListener(topics = "auction-player-sold",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerSold(AuctionPlayerSoldEvent event) {
        if (event.getPlayerId() != null) {
            log.info("Marking playerId={} as SOLD", event.getPlayerId());
            playerRepository.updateStatusById(event.getPlayerId(), PlayerStatus.SOLD);
        }
    }

    @KafkaListener(topics = "auction-player-unsold",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerUnsold(AuctionPlayerUnsoldEvent event) {
        if (event.getPlayerId() != null) {
            log.info("Marking playerId={} as UNSOLD", event.getPlayerId());
            playerRepository.updateStatusById(event.getPlayerId(), PlayerStatus.UNSOLD);
        }
    }

    @KafkaListener(topics = "auction-player-reset",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onPlayerReset(AuctionPlayerResetEvent event) {
        if (event.getPlayerId() != null) {
            log.info("Resetting playerId={} to APPROVED", event.getPlayerId());
            playerRepository.updateStatusById(event.getPlayerId(), PlayerStatus.APPROVED);
        }
    }

    @KafkaListener(topics = "auction-reset",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onAuctionReset(AuctionResetEvent event) {
        List<Long> ids = event.getAffectedPlayerIds();
        if (ids != null && !ids.isEmpty()) {
            log.info("Bulk resetting {} players to APPROVED for tournamentId={}",
                    ids.size(), event.getTournamentId());
            playerRepository.updateStatusByIds(ids, PlayerStatus.APPROVED);
        }
    }

    @KafkaListener(topics = "tournament-deleted",
                   groupId = "${spring.kafka.consumer.group-id}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onTournamentDeleted(TournamentDeletedEvent event) {
        log.info("Deleting all players for tournamentId={}", event.getTournamentId());
        playerRepository.deleteByTournamentId(event.getTournamentId());
    }
}

