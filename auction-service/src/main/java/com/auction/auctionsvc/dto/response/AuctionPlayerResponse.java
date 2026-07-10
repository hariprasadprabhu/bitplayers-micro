package com.auction.auctionsvc.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuctionPlayerResponse {
    private Long id;
    private Long playerId;
    private String playerNumber;
    private String firstName;
    private String lastName;
    private Integer age;
    private String city;
    private String battingStyle;
    private String bowlingStyle;
    private String role;
    private Long basePrice;
    private String auctionStatus;
    private Long soldToTeamId;
    private String soldToTeamName;
    private Long soldPrice;
    private Long tournamentId;
    private Integer sortOrder;
    private String photoUrl;
}

