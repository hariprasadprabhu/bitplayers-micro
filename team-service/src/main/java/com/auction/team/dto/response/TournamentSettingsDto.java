package com.auction.team.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TournamentSettingsDto {
    private Long tournamentId;
    private Long purseAmount;
    private Integer playersPerTeam;
    private Long basePrice;
}

