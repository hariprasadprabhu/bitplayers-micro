package com.auction.auctionsvc.client;

import com.auction.auctionsvc.dto.response.TournamentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "tournament-service", path = "/api/tournaments")
public interface TournamentServiceClient {
    @GetMapping("/public/{id}")
    TournamentDto getTournament(@PathVariable("id") Long tournamentId);
}

