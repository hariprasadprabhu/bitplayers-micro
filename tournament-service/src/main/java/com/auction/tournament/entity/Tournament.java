package com.auction.tournament.entity;

import com.auction.tournament.enums.PaymentMethod;
import com.auction.tournament.enums.TournamentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tournaments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private LocalDate date;
    private String sport;
    private Integer totalTeams;
    private Integer totalPlayers;

    @Builder.Default
    private Integer teamAllowed = 2;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TournamentStatus status = TournamentStatus.UPCOMING;

    private Long purseAmount;
    private Integer playersPerTeam;
    private Long basePrice;
    private Long initialIncrement;

    private String logo;
    private Boolean paymentProofRequired;
    private String paymentCollectionNumber;

    @Enumerated(EnumType.STRING)
    private PaymentMethod acceptedPaymentMethods;
    private Long paymentAmount;

    // registration config flags
    @Builder.Default private Boolean regRequireLastName = false;
    @Builder.Default private Boolean regRequireDob = false;
    @Builder.Default private Boolean regRequirePhoto = false;
    @Builder.Default private Boolean regRequireMobileNumber = false;
    @Builder.Default private Boolean regRequireHandedness = false;
    @Builder.Default private Boolean regRequireTshirtSize = false;
    @Builder.Default private Boolean regRequireTrouserSize = false;
    @Builder.Default private Boolean regRequireJerseyNumber = false;
    @Builder.Default private Boolean regRequireSleeveType = false;
    @Builder.Default private Boolean regRequirePlayerLocation = false;
    @Builder.Default private Boolean regRequireLastSeasonPlayed = false;
    @Builder.Default private Boolean regRequireLastSeasonTeam = false;
    @Builder.Default private Boolean regRequireBowlingStyle = false;

    @Builder.Default
    private Boolean playerRegistrationOpen = true;

    @Builder.Default
    private Boolean canEditAuctionDate = true;

    /** ID of the user who created this tournament (from auth-service) */
    @Column(nullable = false)
    private Long createdById;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) status = TournamentStatus.UPCOMING;
        if (canEditAuctionDate == null) canEditAuctionDate = true;
        if (playerRegistrationOpen == null) playerRegistrationOpen = true;
    }
}

