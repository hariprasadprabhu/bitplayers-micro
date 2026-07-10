package com.auction.auctionsvc.entity;

import com.auction.auctionsvc.enums.AuctionStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Represents a player slot in the auction pool for a given tournament.
 *
 * All cross-service references (player, team, tournament) are stored as plain
 * Long IDs — there are NO JPA foreign key joins to other services' databases.
 * This is the core principle of microservice database isolation.
 */
@Entity
@Table(name = "auction_players")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuctionPlayer {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference to player-service.players.id — nullable for admin-added players */
    private Long playerId;

    @Column(nullable = false)
    private String playerNumber;

    @Column(nullable = false)
    private String firstName;

    private String lastName;
    private Integer age;
    private String city;
    private String battingStyle;
    private String bowlingStyle;

    @Column(nullable = false)
    private String role;

    private Long basePrice;
    private String photo;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AuctionStatus auctionStatus = AuctionStatus.UPCOMING;

    /** Reference to team-service.teams.id — set when SOLD */
    private Long soldToTeamId;

    /** Snapshot of team name at time of sale (for display without cross-service call) */
    private String soldToTeamName;

    private Long soldPrice;

    /** Reference to tournament-service.tournaments.id */
    @Column(nullable = false)
    private Long tournamentId;

    private Integer sortOrder;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (auctionStatus == null) auctionStatus = AuctionStatus.UPCOMING;
    }
}

