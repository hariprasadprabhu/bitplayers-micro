package com.auction.tournament.dto.response;

import lombok.*;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TournamentResponse {
    private Long id;
    private String name;
    private LocalDate date;
    private String sport;
    private Integer totalTeams;
    private Integer totalPlayers;
    private Integer teamAllowed;
    private String status;
    private Long purseAmount;
    private Integer playersPerTeam;
    private Long basePrice;
    private Long initialIncrement;
    private String logo;
    private Boolean paymentProofRequired;
    private String paymentCollectionNumber;
    private String acceptedPaymentMethods;
    private Long paymentAmount;
    private Boolean playerRegistrationOpen;
    private Boolean canEditAuctionDate;
    private Long createdById;
    // registration config
    private Boolean regRequireLastName;
    private Boolean regRequireDob;
    private Boolean regRequirePhoto;
    private Boolean regRequireMobileNumber;
    private Boolean regRequireHandedness;
    private Boolean regRequireTshirtSize;
    private Boolean regRequireTrouserSize;
    private Boolean regRequireJerseyNumber;
    private Boolean regRequireSleeveType;
    private Boolean regRequirePlayerLocation;
    private Boolean regRequireLastSeasonPlayed;
    private Boolean regRequireLastSeasonTeam;
    private Boolean regRequireBowlingStyle;
}

