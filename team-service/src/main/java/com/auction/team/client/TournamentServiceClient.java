package com.auction.team.client;

import com.auction.team.dto.response.TournamentSettingsDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "tournament-service", path = "/api/tournaments")
public interface TournamentServiceClient {
    @GetMapping("/public/{id}")
    TournamentSettingsDto getTournamentSettings(@PathVariable("id") Long tournamentId);
}

