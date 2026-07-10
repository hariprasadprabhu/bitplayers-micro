package com.auction.player.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TournamentConfigDto {
    private Long id;
    private Long basePrice;
    private Integer playersPerTeam;
    private Boolean playerRegistrationOpen;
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

