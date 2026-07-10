package com.auction.team.service;

import com.auction.team.client.TournamentServiceClient;
import com.auction.team.dto.response.TeamPurseResponse;
import com.auction.team.dto.response.TournamentSettingsDto;
import com.auction.team.entity.Team;
import com.auction.team.entity.TeamPurse;
import com.auction.team.exception.ResourceNotFoundException;
import com.auction.team.repository.TeamPurseRepository;
import com.auction.team.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeamPurseService {

    private final TeamPurseRepository purseRepo;
    private final TeamRepository teamRepo;
    private final TournamentServiceClient tournamentClient;

    // ── Pure calculation helpers ─────────────────────────────────────────────

    private static long calcReserved(int remainingSlots, long basePrice) {
        return remainingSlots <= 1 ? 0L : (long) (remainingSlots - 1) * basePrice;
    }

    private static long calcMaxBid(long currentPurse, long reserved) {
        return Math.max(0L, currentPurse - reserved);
    }

    // ── Initialize purse for a newly created team ────────────────────────────

    @Transactional
    public TeamPurse initializePurse(Long teamId, Long tournamentId,
                                     Long purseAmount, Integer playersPerTeam, Long basePrice) {
        purseRepo.deleteByTeamIdAndTournamentId(teamId, tournamentId);

        long teamPurse  = (purseAmount != null && purseAmount > 0) ? purseAmount : 1_000_000L;
        int  ppt        = (playersPerTeam != null) ? playersPerTeam : 11;
        long bp         = (basePrice != null) ? basePrice : 5_000L;

        long reserved = calcReserved(ppt, bp);
        long maxBid   = calcMaxBid(teamPurse, reserved);

        TeamPurse tp = TeamPurse.builder()
                .teamId(teamId).tournamentId(tournamentId)
                .initialPurse(teamPurse).currentPurse(teamPurse).purseUsed(0L)
                .maxBidPerPlayer(maxBid).reservedFund(reserved).availableForBidding(maxBid)
                .playersBought(0).remainingSlots(ppt).build();
        return purseRepo.save(tp);
    }

    // ── Deduct purse when a player is SOLD (Kafka consumer calls this) ───────

    @Transactional
    public TeamPurse deductOnPlayerSold(Long teamId, Long tournamentId, Long soldPrice, Long basePrice) {
        TeamPurse tp = findPurse(teamId, tournamentId);
        long bp = (basePrice != null) ? basePrice : 5_000L;

        tp.setPurseUsed(tp.getPurseUsed() + soldPrice);
        tp.setCurrentPurse(tp.getInitialPurse() - tp.getPurseUsed());
        tp.setPlayersBought(tp.getPlayersBought() + 1);
        tp.setRemainingSlots(tp.getRemainingSlots() - 1);

        long reserved = calcReserved(tp.getRemainingSlots(), bp);
        long maxBid   = calcMaxBid(tp.getCurrentPurse(), reserved);
        tp.setReservedFund(reserved); tp.setMaxBidPerPlayer(maxBid); tp.setAvailableForBidding(maxBid);
        return purseRepo.save(tp);
    }

    // ── Refund purse when a SOLD player is marked unsold or reset ────────────

    @Transactional
    public TeamPurse refundOnPlayerUnsold(Long teamId, Long tournamentId, Long refundAmount, Long basePrice) {
        TeamPurse tp = findPurse(teamId, tournamentId);
        long bp = (basePrice != null) ? basePrice : 5_000L;

        tp.setPurseUsed(Math.max(0L, tp.getPurseUsed() - refundAmount));
        tp.setCurrentPurse(tp.getInitialPurse() - tp.getPurseUsed());
        tp.setPlayersBought(Math.max(0, tp.getPlayersBought() - 1));
        tp.setRemainingSlots(tp.getRemainingSlots() + 1);

        long reserved = calcReserved(tp.getRemainingSlots(), bp);
        long maxBid   = calcMaxBid(tp.getCurrentPurse(), reserved);
        tp.setReservedFund(reserved); tp.setMaxBidPerPlayer(maxBid); tp.setAvailableForBidding(maxBid);
        return purseRepo.save(tp);
    }

    // ── Recalculate all purses when tournament settings change ───────────────

    @Transactional
    public void recalculateAllPurses(Long tournamentId, Long newPurseAmount,
                                     Integer newPlayersPerTeam, Long newBasePrice) {
        List<TeamPurse> purses = purseRepo.findByTournamentId(tournamentId);
        long purse  = (newPurseAmount != null && newPurseAmount > 0) ? newPurseAmount : 1_000_000L;
        long bp     = (newBasePrice != null) ? newBasePrice : 5_000L;

        for (TeamPurse tp : purses) {
            long newCurrent  = Math.max(0L, purse - tp.getPurseUsed());
            long reserved    = calcReserved(tp.getRemainingSlots(), bp);
            long maxBid      = calcMaxBid(newCurrent, reserved);

            tp.setInitialPurse(purse); tp.setCurrentPurse(newCurrent);
            tp.setReservedFund(reserved); tp.setMaxBidPerPlayer(maxBid); tp.setAvailableForBidding(maxBid);
            purseRepo.save(tp);
        }
    }

    // ── Reset all purses for auction reset ───────────────────────────────────

    @Transactional
    public void resetAllPursesForTournament(Long tournamentId, Long purseAmount,
                                             Integer playersPerTeam, Long basePrice) {
        purseRepo.deleteByTournamentId(tournamentId);
        List<Team> teams = teamRepo.findByTournamentId(tournamentId);
        for (Team team : teams) {
            initializePurse(team.getId(), tournamentId, purseAmount, playersPerTeam, basePrice);
        }
        log.info("Reset {} team purses for tournamentId={}", teams.size(), tournamentId);
    }

    // ── Read operations ──────────────────────────────────────────────────────

    public TeamPurseResponse getPurse(Long teamId, Long tournamentId) {
        return toResponse(findPurse(teamId, tournamentId));
    }

    public List<TeamPurseResponse> getAllForTournament(Long tournamentId) {
        return purseRepo.findByTournamentIdOrderByTeamId(tournamentId)
                .stream().map(this::toResponse).toList();
    }

    public TeamPurse findPurse(Long teamId, Long tournamentId) {
        return purseRepo.findByTeamIdAndTournamentId(teamId, tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purse not found for teamId=" + teamId + " tournamentId=" + tournamentId));
    }

    // ── Expose raw purse entity for auction-service feign call ───────────────
    public TeamPurseResponse getPurseForAuction(Long teamId, Long tournamentId) {
        return getPurse(teamId, tournamentId);
    }

    @Transactional
    public void deleteForTeam(Long teamId) {
        purseRepo.deleteByTeamId(teamId);
    }

    @Transactional
    public void deleteForTournament(Long tournamentId) {
        purseRepo.deleteByTournamentId(tournamentId);
    }

    // ── Response mapper ──────────────────────────────────────────────────────

    public TeamPurseResponse toResponse(TeamPurse tp) {
        Team team = teamRepo.findById(tp.getTeamId())
                .orElse(null);
        String teamNumber = team != null ? team.getTeamNumber() : "";
        String teamName   = team != null ? team.getName() : "";
        String logo       = team != null ? team.getLogo() : null;

        return TeamPurseResponse.builder()
                .id(tp.getId()).teamId(tp.getTeamId()).teamNumber(teamNumber)
                .teamName(teamName).tournamentId(tp.getTournamentId()).logoUrl(logo)
                .initialPurse(tp.getInitialPurse()).currentPurse(tp.getCurrentPurse())
                .purseUsed(tp.getPurseUsed()).maxBidPerPlayer(tp.getMaxBidPerPlayer())
                .reservedFund(tp.getReservedFund()).availableForBidding(tp.getAvailableForBidding())
                .playersBought(tp.getPlayersBought()).remainingSlots(tp.getRemainingSlots()).build();
    }
}

