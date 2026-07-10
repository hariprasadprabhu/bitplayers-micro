package com.auction.team.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "team_purse", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"team_id", "tournament_id"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TeamPurse {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "tournament_id", nullable = false)
    private Long tournamentId;

    @Column(nullable = false)
    private Long initialPurse;

    @Column(nullable = false)
    private Long currentPurse;

    @Column(nullable = false)
    @Builder.Default
    private Long purseUsed = 0L;

    @Column(nullable = false)
    private Long maxBidPerPlayer;

    @Column(nullable = false)
    private Long reservedFund;

    @Column(nullable = false)
    private Long availableForBidding;

    @Column(nullable = false)
    @Builder.Default
    private Integer playersBought = 0;

    @Column(nullable = false)
    private Integer remainingSlots;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }
}

