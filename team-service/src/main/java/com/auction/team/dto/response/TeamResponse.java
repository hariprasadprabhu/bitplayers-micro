package com.auction.team.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TeamResponse {
    private Long id;
    private String teamNumber;
    private String name;
    private String ownerName;
    private String mobileNumber;
    private String logoUrl;
    private Long tournamentId;
}

