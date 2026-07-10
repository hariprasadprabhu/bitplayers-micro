package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by player-service when a player is REJECTED.
 * Consumed by auction-service to remove the player from the pool (if present).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerRejectedEvent implements Serializable {
    private Long playerId;
    private Long tournamentId;
}

