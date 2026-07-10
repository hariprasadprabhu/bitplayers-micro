package com.auction.team.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TeamPurseResponse {
    private Long id;
    private Long teamId;
    private String teamNumber;
    private String teamName;
    private Long tournamentId;
    private String logoUrl;
    private Long initialPurse;
    private Long currentPurse;
    private Long purseUsed;
    private Long maxBidPerPlayer;
    private Long reservedFund;
    private Long availableForBidding;
    private Integer playersBought;
    private Integer remainingSlots;
}

