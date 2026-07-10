package com.auction.auctionsvc.dto.request;

import lombok.Data;

@Data
public class AuctionPlayerRequest {
    private String playerNumber;
    private String firstName;
    private String lastName;
    private Integer age;
    private String city;
    private String battingStyle;
    private String bowlingStyle;
    private String role;
    private Long basePrice;
    private String photo;
}

