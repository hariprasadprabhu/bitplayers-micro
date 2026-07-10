package com.auction.team.service;

import com.auction.team.client.TournamentServiceClient;
import com.auction.team.dto.request.TeamRequest;
import com.auction.team.dto.response.TeamResponse;
import com.auction.team.dto.response.TournamentSettingsDto;
import com.auction.team.entity.Team;
import com.auction.team.exception.ResourceNotFoundException;
import com.auction.team.kafka.producer.TeamEventProducer;
import com.auction.team.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepo;
    private final TeamPurseService teamPurseService;
    private final TournamentServiceClient tournamentClient;
    private final TeamEventProducer eventProducer;

    public List<TeamResponse> getAllByTournament(Long tournamentId, String userEmail) {
        return teamRepo.findByTournamentId(tournamentId).stream().map(this::toResponse).toList();
    }

    public TeamResponse getById(Long id, String userEmail) {
        return toResponse(findTeam(id));
    }

    @Transactional
    public TeamResponse create(Long tournamentId, TeamRequest req, String userEmail, Long userId) {
        // Fetch tournament settings to initialize purse
        TournamentSettingsDto settings = tournamentClient.getTournamentSettings(tournamentId);

        long count = teamRepo.countByTournamentId(tournamentId);
        String teamNumber = String.format("T%03d", count + 1);

        Team team = Team.builder()
                .teamNumber(teamNumber).name(req.getName())
                .ownerName(req.getOwnerName()).mobileNumber(req.getMobileNumber())
                .logo(req.getLogo())
                .tournamentId(tournamentId).createdById(userId).build();
        team = teamRepo.save(team);

        // Initialize purse using current tournament settings
        teamPurseService.initializePurse(
                team.getId(), tournamentId,
                settings.getPurseAmount(), settings.getPlayersPerTeam(), settings.getBasePrice());

        return toResponse(team);
    }

    @Transactional
    public TeamResponse update(Long id, TeamRequest req, String userEmail) {
        Team team = findTeam(id);
        if (req.getName() != null) team.setName(req.getName());
        if (req.getOwnerName() != null) team.setOwnerName(req.getOwnerName());
        if (req.getMobileNumber() != null) team.setMobileNumber(req.getMobileNumber());
        if (req.getLogo() != null && !req.getLogo().isBlank()) team.setLogo(req.getLogo());
        return toResponse(teamRepo.save(team));
    }

    @Transactional
    public void delete(Long id, String userEmail) {
        Team team = findTeam(id);
        teamPurseService.deleteForTeam(id);
        teamRepo.delete(team);
        eventProducer.publishTeamDeleted(id, team.getTournamentId());
    }

    @Transactional
    public void deleteAllForTournament(Long tournamentId) {
        teamPurseService.deleteForTournament(tournamentId);
        teamRepo.deleteByTournamentId(tournamentId);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    public Team findTeam(Long id) {
        return teamRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + id));
    }

    public TeamResponse toResponse(Team t) {
        return TeamResponse.builder()
                .id(t.getId()).teamNumber(t.getTeamNumber()).name(t.getName())
                .ownerName(t.getOwnerName()).mobileNumber(t.getMobileNumber())
                .logoUrl(t.getLogo()).tournamentId(t.getTournamentId()).build();
    }
}

