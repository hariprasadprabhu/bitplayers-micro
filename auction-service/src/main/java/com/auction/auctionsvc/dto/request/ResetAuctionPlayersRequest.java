package com.auction.auctionsvc.dto.request;

import lombok.Data;
import java.util.List;

@Data
public class ResetAuctionPlayersRequest {
    private List<Long> playerIds;
}

