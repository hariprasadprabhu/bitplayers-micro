package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Compensation event published by team-service when a purse deduction fails.
 * Consumed by auction-service to rollback the SOLD status to UPCOMING.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurseDeductionFailedEvent implements Serializable {
    private Long auctionPlayerId;
    private Long playerId;
    private Long teamId;
    private Long tournamentId;
    private Long soldPrice;
    private String reason;
    private String sagaId;
}

