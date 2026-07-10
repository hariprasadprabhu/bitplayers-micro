package com.auction.auctionsvc.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TournamentDto {
    private Long id;
    private Long basePrice;
    private Integer playersPerTeam;
    private Long purseAmount;
}

