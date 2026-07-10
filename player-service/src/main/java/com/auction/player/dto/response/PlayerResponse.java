package com.auction.player.dto.response;

import lombok.*;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PlayerResponse {
    private Long id;
    private String playerNumber;
    private String firstName;
    private String lastName;
    private LocalDate dob;
    private String role;
    private String mobileNumber;
    private String photoUrl;
    private String paymentProof;
    private String handedness;
    private String tshirtSize;
    private String trouserSize;
    private String jerseyNumber;
    private String sleeveType;
    private String playerLocation;
    private Boolean lastSeasonPlayed;
    private String lastSeasonTeam;
    private String bowlingStyle;
    private String status;
    private Long tournamentId;
}

