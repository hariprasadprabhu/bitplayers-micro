package com.auction.player.dto.request;

import lombok.Data;
import java.time.LocalDate;

@Data
public class PlayerRegisterRequest {
    private String firstName;
    private String lastName;
    private LocalDate dob;
    private String role;
    private String photo;
    private String paymentProof;
    private String mobileNumber;
    private String handedness;
    private String tshirtSize;
    private String trouserSize;
    private String jerseyNumber;
    private String sleeveType;
    private String playerLocation;
    private Boolean lastSeasonPlayed;
    private String lastSeasonTeam;
    private String bowlingStyle;
}

