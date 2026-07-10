package com.auction.auctionsvc.dto.request;

import lombok.Data;

@Data
public class SellPlayerRequest {
    private Long teamId;
    private Long soldPrice;
}

