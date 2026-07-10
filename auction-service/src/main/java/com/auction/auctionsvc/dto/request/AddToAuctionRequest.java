package com.auction.auctionsvc.dto.request;

import lombok.Data;

@Data
public class AddToAuctionRequest {
    private Integer age;
    private String city;
    private String battingStyle;
    private String bowlingStyle;
    private Long basePrice;
}

