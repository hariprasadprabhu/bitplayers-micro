package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by team-service when a team is deleted.
 * Consumed by auction-service to handle players sold to the deleted team
 * (sets their sold_to_team_id to null so data is not orphaned).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamDeletedEvent implements Serializable {
    private Long teamId;
    private Long tournamentId;
}

