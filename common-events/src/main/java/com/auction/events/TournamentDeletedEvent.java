package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by tournament-service when a tournament is deleted.
 * Consumed by team-service, player-service, and auction-service
 * to delete all related data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentDeletedEvent implements Serializable {
    private Long tournamentId;
}

