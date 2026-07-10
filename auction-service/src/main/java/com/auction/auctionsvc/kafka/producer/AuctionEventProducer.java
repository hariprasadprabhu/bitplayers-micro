package com.auction.auctionsvc.kafka.producer;

import com.auction.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuctionEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public String publishPlayerSold(Long auctionPlayerId, Long playerId, Long teamId,
                                    Long tournamentId, Long soldPrice) {
        String sagaId = UUID.randomUUID().toString();
        AuctionPlayerSoldEvent event = AuctionPlayerSoldEvent.builder()
                .auctionPlayerId(auctionPlayerId).playerId(playerId)
                .teamId(teamId).tournamentId(tournamentId)
                .soldPrice(soldPrice).sagaId(sagaId).build();
        kafkaTemplate.send("auction-player-sold", auctionPlayerId.toString(), event);
        log.info("Published AuctionPlayerSoldEvent auctionPlayerId={} sagaId={}", auctionPlayerId, sagaId);
        return sagaId;
    }

    public void publishPlayerUnsold(Long auctionPlayerId, Long playerId, Long previousTeamId,
                                    Long tournamentId, Long refundAmount) {
        AuctionPlayerUnsoldEvent event = AuctionPlayerUnsoldEvent.builder()
                .auctionPlayerId(auctionPlayerId).playerId(playerId)
                .previousTeamId(previousTeamId).tournamentId(tournamentId)
                .refundAmount(refundAmount != null ? refundAmount : 0L)
                .sagaId(UUID.randomUUID().toString()).build();
        kafkaTemplate.send("auction-player-unsold", auctionPlayerId.toString(), event);
        log.info("Published AuctionPlayerUnsoldEvent auctionPlayerId={}", auctionPlayerId);
    }

    public void publishPlayerReset(Long auctionPlayerId, Long playerId, Long previousTeamId,
                                   Long tournamentId, Long refundAmount) {
        AuctionPlayerResetEvent event = AuctionPlayerResetEvent.builder()
                .auctionPlayerId(auctionPlayerId).playerId(playerId)
                .previousTeamId(previousTeamId).tournamentId(tournamentId)
                .refundAmount(refundAmount != null ? refundAmount : 0L)
                .sagaId(UUID.randomUUID().toString()).build();
        kafkaTemplate.send("auction-player-reset", auctionPlayerId.toString(), event);
        log.info("Published AuctionPlayerResetEvent auctionPlayerId={}", auctionPlayerId);
    }

    public void publishAuctionReset(Long tournamentId, List<Long> affectedPlayerIds) {
        AuctionResetEvent event = AuctionResetEvent.builder()
                .tournamentId(tournamentId).affectedPlayerIds(affectedPlayerIds)
                .sagaId(UUID.randomUUID().toString()).build();
        kafkaTemplate.send("auction-reset", tournamentId.toString(), event);
        log.info("Published AuctionResetEvent tournamentId={} affectedPlayers={}",
                tournamentId, affectedPlayerIds.size());
    }
}

