package com.auction.player.kafka.producer;

import com.auction.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PlayerEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishApproved(PlayerApprovedEvent event) {
        kafkaTemplate.send("player-approved", event.getPlayerId().toString(), event);
        log.info("Published PlayerApprovedEvent playerId={}", event.getPlayerId());
    }

    public void publishRejected(Long playerId, Long tournamentId) {
        PlayerRejectedEvent event = PlayerRejectedEvent.builder()
                .playerId(playerId).tournamentId(tournamentId).build();
        kafkaTemplate.send("player-rejected", playerId.toString(), event);
        log.info("Published PlayerRejectedEvent playerId={}", playerId);
    }

    public void publishDeleted(Long playerId, Long tournamentId) {
        PlayerDeletedEvent event = PlayerDeletedEvent.builder()
                .playerId(playerId).tournamentId(tournamentId).build();
        kafkaTemplate.send("player-deleted", playerId.toString(), event);
        log.info("Published PlayerDeletedEvent playerId={}", playerId);
    }
}

