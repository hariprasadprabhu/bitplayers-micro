package com.auction.tournament.dto.request;

import com.auction.tournament.enums.PaymentMethod;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TournamentRequest {
    private String name;
    private LocalDate date;
    private String sport;
    private Integer totalTeams;
    private Integer totalPlayers;
    private Long purseAmount;
    private Integer playersPerTeam;
    private Long basePrice;
    private Long initialIncrement;
    private String status;
    private String logo;
    private Boolean paymentProofRequired;
    private String paymentCollectionNumber;
    private PaymentMethod acceptedPaymentMethods;
    private Long paymentAmount;
    private Boolean playerRegistrationOpen;
}

