package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by auction-service when a sold player is marked UNSOLD.
 * Consumed by:
 *   - team-service   → refunds soldPrice back to team purse
 *   - player-service → updates player status to UNSOLD
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionPlayerUnsoldEvent implements Serializable {
    private Long auctionPlayerId;
    private Long playerId;          // nullable
    private Long previousTeamId;    // may be null (player was never sold)
    private Long tournamentId;
    private Long refundAmount;      // 0 if player was never sold
    private String sagaId;
}

