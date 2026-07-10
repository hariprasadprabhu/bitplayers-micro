package com.auction.tournament.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SponsorResponse {
    private Long id;
    private String name;
    private String personName;
    private String personImageUrl;
    private Long tournamentId;
}

