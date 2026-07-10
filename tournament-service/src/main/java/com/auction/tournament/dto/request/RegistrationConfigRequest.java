package com.auction.tournament.dto.request;

import lombok.Data;

@Data
public class RegistrationConfigRequest {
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

