package com.auction.team.kafka.producer;

import com.auction.events.TeamDeletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TeamEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishTeamDeleted(Long teamId, Long tournamentId) {
        TeamDeletedEvent event = TeamDeletedEvent.builder()
                .teamId(teamId).tournamentId(tournamentId).build();
        kafkaTemplate.send("team-deleted", teamId.toString(), event);
        log.info("Published TeamDeletedEvent teamId={} tournamentId={}", teamId, tournamentId);
    }
}

