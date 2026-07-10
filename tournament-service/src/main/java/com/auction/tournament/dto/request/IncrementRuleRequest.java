package com.auction.tournament.dto.request;

import lombok.Data;

@Data
public class IncrementRuleRequest {
    private Long fromAmount;
    private Long toAmount;
    private Long incrementBy;
}

