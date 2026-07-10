package com.auction.player.entity;

import com.auction.player.enums.PlayerStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "players")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Player {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String playerNumber;

    @Column(nullable = false)
    private String firstName;

    private String lastName;
    private LocalDate dob;

    @Column(nullable = false)
    private String role;

    private String mobileNumber;
    private String photo;
    private String paymentProof;
    private String handedness;
    private String tshirtSize;
    private String trouserSize;
    private String jerseyNumber;
    private String sleeveType;
    private String playerLocation;
    private Boolean lastSeasonPlayed;
    private String lastSeasonTeam;
    private String bowlingStyle;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(255) check (status in ('PENDING','APPROVED','REJECTED','SOLD','UNSOLD'))")
    @Builder.Default
    private PlayerStatus status = PlayerStatus.PENDING;

    /** tournament-service tournament ID — plain Long, no JPA join */
    @Column(nullable = false)
    private Long tournamentId;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) status = PlayerStatus.PENDING;
    }
}

