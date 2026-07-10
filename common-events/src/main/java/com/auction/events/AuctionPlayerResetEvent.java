package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by auction-service when a specific auction player is reset back to UPCOMING.
 * Consumed by:
 *   - team-service   → refunds soldPrice (if was sold)
 *   - player-service → sets player status back to APPROVED
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionPlayerResetEvent implements Serializable {
    private Long auctionPlayerId;
    private Long playerId;           // nullable
    private Long previousTeamId;     // null if was not sold
    private Long tournamentId;
    private Long refundAmount;       // 0 if was not sold
    private String sagaId;
}

