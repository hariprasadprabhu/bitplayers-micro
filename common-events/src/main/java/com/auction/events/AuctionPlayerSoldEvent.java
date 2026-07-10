package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by auction-service when a player is SOLD.
 * Consumed by:
 *   - team-service   → deducts soldPrice from team purse
 *   - player-service → updates player status to SOLD
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionPlayerSoldEvent implements Serializable {
    private Long auctionPlayerId;
    private Long playerId;          // nullable (manually added players have no linked player)
    private Long teamId;
    private Long tournamentId;
    private Long soldPrice;
    private String sagaId;          // used for idempotency / saga correlation
}

