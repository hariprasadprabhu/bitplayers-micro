package com.auction.tournament.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class IncrementRuleResponse {
    private Long id;
    private Long fromAmount;
    private Long toAmount;
    private Long incrementBy;
    private Long tournamentId;
}

