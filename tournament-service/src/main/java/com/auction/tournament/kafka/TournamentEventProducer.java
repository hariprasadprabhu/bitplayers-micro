package com.auction.tournament.kafka;

import com.auction.events.TournamentDeletedEvent;
import com.auction.events.TournamentSettingsUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TournamentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishSettingsUpdated(TournamentSettingsUpdatedEvent event) {
        kafkaTemplate.send("tournament-settings-updated", event.getTournamentId().toString(), event);
        log.info("Published TournamentSettingsUpdatedEvent for tournamentId={}", event.getTournamentId());
    }

    public void publishDeleted(TournamentDeletedEvent event) {
        kafkaTemplate.send("tournament-deleted", event.getTournamentId().toString(), event);
        log.info("Published TournamentDeletedEvent for tournamentId={}", event.getTournamentId());
    }
}

