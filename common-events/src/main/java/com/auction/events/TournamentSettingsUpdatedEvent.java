package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by tournament-service when auction-critical settings change.
 * Consumed by:
 *   - team-service   → recalculates all team purses
 *   - auction-service → updates base prices on UPCOMING auction players
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentSettingsUpdatedEvent implements Serializable {
    private Long tournamentId;
    private Long purseAmount;
    private Integer playersPerTeam;
    private Long basePrice;
    private Long initialIncrement;
    /** true if these changed and auction must be reset */
    private boolean auctionResetRequired;
}

