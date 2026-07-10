package com.auction.player.client;

import com.auction.player.dto.response.TournamentConfigDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "tournament-service", path = "/api/tournaments")
public interface TournamentServiceClient {
    @GetMapping("/public/{id}")
    TournamentConfigDto getTournamentConfig(@PathVariable("id") Long tournamentId);
}

