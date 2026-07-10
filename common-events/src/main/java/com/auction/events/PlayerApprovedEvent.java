package com.auction.events;

import lombok.*;
import java.io.Serializable;

/**
 * Published by player-service when a player is APPROVED.
 * Consumed by auction-service to auto-promote the player into the auction pool.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerApprovedEvent implements Serializable {
    private Long playerId;
    private Long tournamentId;
    private String playerNumber;
    private String firstName;
    private String lastName;
    private String role;
    private String photo;
    private Long basePrice;       // from tournament at the time of approval
}

