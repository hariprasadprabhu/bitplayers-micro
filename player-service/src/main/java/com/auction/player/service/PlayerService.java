package com.auction.player.service;

import com.auction.events.PlayerApprovedEvent;
import com.auction.player.client.TournamentServiceClient;
import com.auction.player.dto.request.PlayerRegisterRequest;
import com.auction.player.dto.response.PlayerResponse;
import com.auction.player.dto.response.TournamentConfigDto;
import com.auction.player.entity.Player;
import com.auction.player.enums.PlayerStatus;
import com.auction.player.exception.ResourceNotFoundException;
import com.auction.player.kafka.producer.PlayerEventProducer;
import com.auction.player.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepo;
    private final TournamentServiceClient tournamentClient;
    private final PlayerEventProducer eventProducer;

    // ── Public self-registration ──────────────────────────────────────────────

    @Transactional
    public PlayerResponse register(Long tournamentId, PlayerRegisterRequest req) {
        TournamentConfigDto config = tournamentClient.getTournamentConfig(tournamentId);

        if (Boolean.FALSE.equals(config.getPlayerRegistrationOpen())) {
            throw new IllegalArgumentException("Player registration is closed for this tournament.");
        }
        validateMandatoryFields(req, config);

        long count = playerRepo.countByTournamentId(tournamentId);
        String playerNumber = String.format("P%03d", count + 1);

        Player player = buildPlayer(req, playerNumber, tournamentId, PlayerStatus.PENDING);
        return toResponse(playerRepo.save(player));
    }

    // ── Bulk register (authenticated admin) ──────────────────────────────────

    @Transactional
    public List<PlayerResponse> bulkRegister(Long tournamentId, List<PlayerRegisterRequest> reqs) {
        TournamentConfigDto config = tournamentClient.getTournamentConfig(tournamentId);
        long count = playerRepo.countByTournamentId(tournamentId);
        int[] idx = {0};
        return reqs.stream().map(req -> {
            String pn = String.format("P%03d", count + idx[0] + 1);
            idx[0]++;
            return toResponse(playerRepo.save(buildPlayer(req, pn, tournamentId, PlayerStatus.PENDING)));
        }).toList();
    }

    // ── List (admin) ──────────────────────────────────────────────────────────

    public List<PlayerResponse> getAllByTournament(Long tournamentId, String statusFilter) {
        List<Player> players;
        if (statusFilter != null && !statusFilter.isBlank()) {
            players = playerRepo.findByTournamentIdAndStatus(
                    tournamentId, PlayerStatus.valueOf(statusFilter.toUpperCase()));
        } else {
            players = playerRepo.findByTournamentId(tournamentId);
        }
        return players.stream().map(this::toResponse).toList();
    }

    public PlayerResponse getById(Long id) {
        return toResponse(findPlayer(id));
    }

    // ── Approve ───────────────────────────────────────────────────────────────

    @Transactional
    public PlayerResponse approve(Long id) {
        Player player = findPlayer(id);
        player.setStatus(PlayerStatus.APPROVED);
        playerRepo.save(player);

        // Fetch tournament base price for the event
        Long basePrice = null;
        try {
            TournamentConfigDto config = tournamentClient.getTournamentConfig(player.getTournamentId());
            basePrice = config.getBasePrice();
        } catch (Exception ignored) {}

        // Publish event → auction-service will auto-promote to auction pool
        PlayerApprovedEvent event = PlayerApprovedEvent.builder()
                .playerId(player.getId())
                .tournamentId(player.getTournamentId())
                .playerNumber(player.getPlayerNumber())
                .firstName(player.getFirstName())
                .lastName(player.getLastName())
                .role(player.getRole())
                .photo(player.getPhoto())
                .basePrice(basePrice)
                .build();
        eventProducer.publishApproved(event);

        return toResponse(player);
    }

    // ── Reject ────────────────────────────────────────────────────────────────

    @Transactional
    public PlayerResponse reject(Long id) {
        Player player = findPlayer(id);
        player.setStatus(PlayerStatus.REJECTED);
        playerRepo.save(player);
        eventProducer.publishRejected(player.getId(), player.getTournamentId());
        return toResponse(player);
    }

    // ── Bulk approve ─────────────────────────────────────────────────────────

    @Transactional
    public List<PlayerResponse> bulkApprove(List<Long> ids) {
        return ids.stream().map(this::approve).toList();
    }

    // ── Bulk reject ──────────────────────────────────────────────────────────

    @Transactional
    public List<PlayerResponse> bulkReject(List<Long> ids) {
        return ids.stream().map(this::reject).toList();
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Transactional
    public void delete(Long id) {
        Player player = findPlayer(id);
        Long tournamentId = player.getTournamentId();
        playerRepo.delete(player);
        eventProducer.publishDeleted(id, tournamentId);
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Transactional
    public PlayerResponse update(Long id, PlayerRegisterRequest req) {
        Player player = findPlayer(id);
        if (req.getFirstName() != null) player.setFirstName(req.getFirstName());
        if (req.getLastName() != null) player.setLastName(req.getLastName());
        if (req.getDob() != null) player.setDob(req.getDob());
        if (req.getRole() != null) player.setRole(req.getRole());
        if (req.getMobileNumber() != null) player.setMobileNumber(req.getMobileNumber());
        if (req.getPhoto() != null) player.setPhoto(req.getPhoto());
        if (req.getHandedness() != null) player.setHandedness(req.getHandedness());
        if (req.getTshirtSize() != null) player.setTshirtSize(req.getTshirtSize());
        if (req.getTrouserSize() != null) player.setTrouserSize(req.getTrouserSize());
        if (req.getJerseyNumber() != null) player.setJerseyNumber(req.getJerseyNumber());
        if (req.getSleeveType() != null) player.setSleeveType(req.getSleeveType());
        if (req.getPlayerLocation() != null) player.setPlayerLocation(req.getPlayerLocation());
        if (req.getLastSeasonPlayed() != null) player.setLastSeasonPlayed(req.getLastSeasonPlayed());
        if (req.getLastSeasonTeam() != null) player.setLastSeasonTeam(req.getLastSeasonTeam());
        if (req.getBowlingStyle() != null) player.setBowlingStyle(req.getBowlingStyle());
        return toResponse(playerRepo.save(player));
    }

    // ── Internal: get player info (called by auction-service via Feign) ───────

    public PlayerResponse getPlayerInternal(Long id) {
        return toResponse(findPlayer(id));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Player findPlayer(Long id) {
        return playerRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + id));
    }

    private Player buildPlayer(PlayerRegisterRequest req, String playerNumber,
                               Long tournamentId, PlayerStatus status) {
        return Player.builder()
                .playerNumber(playerNumber).firstName(req.getFirstName()).lastName(req.getLastName())
                .dob(req.getDob()).role(req.getRole()).photo(req.getPhoto())
                .paymentProof(req.getPaymentProof()).mobileNumber(req.getMobileNumber())
                .handedness(req.getHandedness()).tshirtSize(req.getTshirtSize())
                .trouserSize(req.getTrouserSize()).jerseyNumber(req.getJerseyNumber())
                .sleeveType(req.getSleeveType()).playerLocation(req.getPlayerLocation())
                .lastSeasonPlayed(req.getLastSeasonPlayed()).lastSeasonTeam(req.getLastSeasonTeam())
                .bowlingStyle(req.getBowlingStyle()).status(status).tournamentId(tournamentId).build();
    }

    private void validateMandatoryFields(PlayerRegisterRequest req, TournamentConfigDto config) {
        if (Boolean.TRUE.equals(config.getRegRequireLastName()) && isBlank(req.getLastName()))
            throw new IllegalArgumentException("Last name is required.");
        if (Boolean.TRUE.equals(config.getRegRequireDob()) && req.getDob() == null)
            throw new IllegalArgumentException("Date of birth is required.");
        if (Boolean.TRUE.equals(config.getRegRequirePhoto()) && isBlank(req.getPhoto()))
            throw new IllegalArgumentException("Photo is required.");
        if (Boolean.TRUE.equals(config.getRegRequireMobileNumber()) && isBlank(req.getMobileNumber()))
            throw new IllegalArgumentException("Mobile number is required.");
        if (Boolean.TRUE.equals(config.getRegRequireHandedness()) && isBlank(req.getHandedness()))
            throw new IllegalArgumentException("Handedness is required.");
        if (Boolean.TRUE.equals(config.getRegRequireTshirtSize()) && isBlank(req.getTshirtSize()))
            throw new IllegalArgumentException("T-shirt size is required.");
        if (Boolean.TRUE.equals(config.getRegRequireTrouserSize()) && isBlank(req.getTrouserSize()))
            throw new IllegalArgumentException("Trouser size is required.");
        if (Boolean.TRUE.equals(config.getRegRequireJerseyNumber()) && isBlank(req.getJerseyNumber()))
            throw new IllegalArgumentException("Jersey number is required.");
        if (Boolean.TRUE.equals(config.getRegRequireSleeveType()) && isBlank(req.getSleeveType()))
            throw new IllegalArgumentException("Sleeve type is required.");
        if (Boolean.TRUE.equals(config.getRegRequirePlayerLocation()) && isBlank(req.getPlayerLocation()))
            throw new IllegalArgumentException("Player location is required.");
        if (Boolean.TRUE.equals(config.getRegRequireBowlingStyle()) && isBlank(req.getBowlingStyle()))
            throw new IllegalArgumentException("Bowling style is required.");
    }

    private boolean isBlank(String s) { return s == null || s.isBlank(); }

    public PlayerResponse toResponse(Player p) {
        return PlayerResponse.builder()
                .id(p.getId()).playerNumber(p.getPlayerNumber()).firstName(p.getFirstName())
                .lastName(p.getLastName()).dob(p.getDob()).role(p.getRole())
                .mobileNumber(p.getMobileNumber()).photoUrl(p.getPhoto())
                .paymentProof(p.getPaymentProof())
                .handedness(p.getHandedness()).tshirtSize(p.getTshirtSize())
                .trouserSize(p.getTrouserSize()).jerseyNumber(p.getJerseyNumber())
                .sleeveType(p.getSleeveType()).playerLocation(p.getPlayerLocation())
                .lastSeasonPlayed(p.getLastSeasonPlayed()).lastSeasonTeam(p.getLastSeasonTeam())
                .bowlingStyle(p.getBowlingStyle())
                .status(p.getStatus().name()).tournamentId(p.getTournamentId()).build();
    }
}

