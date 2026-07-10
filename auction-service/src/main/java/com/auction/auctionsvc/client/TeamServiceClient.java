package com.auction.auctionsvc.client;

import com.auction.auctionsvc.dto.response.TeamPurseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "team-service", path = "/api/team-purse")
public interface TeamServiceClient {

    /** Get team purse for real-time bid validation */
    @GetMapping("/internal/team/{teamId}/tournament/{tournamentId}")
    TeamPurseDto getTeamPurse(@PathVariable("teamId") Long teamId,
                               @PathVariable("tournamentId") Long tournamentId);
}

