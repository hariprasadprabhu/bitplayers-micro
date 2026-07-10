package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by player-service when a player is deleted.
 * Consumed by auction-service to remove the player from the auction pool
 * and refund any purse amount if the player was SOLD.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerDeletedEvent implements Serializable {
    private Long playerId;
    private Long tournamentId;
}

