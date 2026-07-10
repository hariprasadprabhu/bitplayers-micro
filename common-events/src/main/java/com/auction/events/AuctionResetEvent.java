package com.auction.events;

import lombok.*;
import java.io.Serializable;
import java.util.List;

/**
 * Published by auction-service when the ENTIRE auction is reset for a tournament.
 * Consumed by:
 *   - team-service   → deletes all team purses and re-initializes them
 *   - player-service → resets all SOLD/UNSOLD players back to APPROVED
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionResetEvent implements Serializable {
    private Long tournamentId;
    /** IDs of players that were sold/unsold and need status reset to APPROVED */
    private List<Long> affectedPlayerIds;
    private String sagaId;
}

