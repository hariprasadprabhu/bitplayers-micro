package com.auction.tournament.service;

import com.auction.events.TournamentDeletedEvent;
import com.auction.events.TournamentSettingsUpdatedEvent;
import com.auction.tournament.client.AuthServiceClient;
import com.auction.tournament.dto.request.RegistrationConfigRequest;
import com.auction.tournament.dto.request.TournamentRequest;
import com.auction.tournament.dto.response.TournamentResponse;
import com.auction.tournament.dto.response.UserResponse;
import com.auction.tournament.entity.Tournament;
import com.auction.tournament.enums.TournamentStatus;
import com.auction.tournament.exception.ResourceNotFoundException;
import com.auction.tournament.kafka.TournamentEventProducer;
import com.auction.tournament.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TournamentEventProducer eventProducer;
    private final AuthServiceClient authServiceClient;

    public List<TournamentResponse> getAll(String userEmail) {
        UserResponse user = authServiceClient.getUserByEmail(userEmail);
        return tournamentRepository.findByCreatedById(user.getId())
                .stream().map(this::toResponse).toList();
    }

    public TournamentResponse getById(Long id, String userEmail) {
        return toResponse(findAndVerifyOwner(id, userEmail));
    }

    public TournamentResponse getPublicDetails(Long id) {
        return toResponse(findById(id));
    }

    public TournamentResponse create(TournamentRequest req, String userEmail) {
        UserResponse user = authServiceClient.getUserByEmail(userEmail);
        Tournament t = Tournament.builder()
                .name(req.getName()).date(req.getDate()).sport(req.getSport())
                .totalTeams(req.getTotalTeams()).totalPlayers(req.getTotalPlayers())
                .teamAllowed(2)
                .purseAmount(req.getPurseAmount()).playersPerTeam(req.getPlayersPerTeam())
                .basePrice(req.getBasePrice()).initialIncrement(req.getInitialIncrement())
                .status(parseStatus(req.getStatus(), TournamentStatus.UPCOMING))
                .logo(req.getLogo())
                .paymentProofRequired(req.getPaymentProofRequired())
                .paymentCollectionNumber(req.getPaymentCollectionNumber())
                .acceptedPaymentMethods(req.getAcceptedPaymentMethods())
                .paymentAmount(req.getPaymentAmount())
                .playerRegistrationOpen(req.getPlayerRegistrationOpen() != null ? req.getPlayerRegistrationOpen() : true)
                .createdById(user.getId())
                .build();
        return toResponse(tournamentRepository.save(t));
    }

    @Transactional
    public TournamentResponse update(Long id, TournamentRequest req, String userEmail) {
        Tournament t = findAndVerifyOwner(id, userEmail);

        Long oldBasePrice     = t.getBasePrice();
        Long oldInitIncrement = t.getInitialIncrement();
        Integer oldPPT        = t.getPlayersPerTeam();
        Long oldPurse         = t.getPurseAmount();

        boolean auctionDateChanging = !Objects.equals(req.getDate(), t.getDate());
        if (auctionDateChanging) {
            if (Boolean.FALSE.equals(t.getCanEditAuctionDate())) {
                throw new IllegalStateException("Auction date has already been modified once and cannot be changed again.");
            }
            t.setCanEditAuctionDate(false);
        }

        t.setName(req.getName()); t.setDate(req.getDate()); t.setSport(req.getSport());
        t.setTotalTeams(req.getTotalTeams()); t.setTotalPlayers(req.getTotalPlayers());
        t.setPurseAmount(req.getPurseAmount()); t.setPlayersPerTeam(req.getPlayersPerTeam());
        t.setBasePrice(req.getBasePrice()); t.setInitialIncrement(req.getInitialIncrement());
        if (req.getStatus() != null) t.setStatus(parseStatus(req.getStatus(), t.getStatus()));
        if (req.getLogo() != null && !req.getLogo().isBlank()) t.setLogo(req.getLogo());
        if (req.getPaymentProofRequired() != null) t.setPaymentProofRequired(req.getPaymentProofRequired());
        if (req.getPaymentCollectionNumber() != null) t.setPaymentCollectionNumber(req.getPaymentCollectionNumber());
        if (req.getAcceptedPaymentMethods() != null) t.setAcceptedPaymentMethods(req.getAcceptedPaymentMethods());
        if (req.getPaymentAmount() != null) t.setPaymentAmount(req.getPaymentAmount());
        if (req.getPlayerRegistrationOpen() != null) t.setPlayerRegistrationOpen(req.getPlayerRegistrationOpen());

        Tournament saved = tournamentRepository.save(t);

        boolean auctionFieldChanged =
                !Objects.equals(req.getBasePrice(), oldBasePrice) ||
                !Objects.equals(req.getInitialIncrement(), oldInitIncrement) ||
                !Objects.equals(req.getPlayersPerTeam(), oldPPT) ||
                !Objects.equals(req.getPurseAmount(), oldPurse);

        // Publish settings-updated event (downstream services will react)
        TournamentSettingsUpdatedEvent event = TournamentSettingsUpdatedEvent.builder()
                .tournamentId(saved.getId())
                .purseAmount(saved.getPurseAmount())
                .playersPerTeam(saved.getPlayersPerTeam())
                .basePrice(saved.getBasePrice())
                .initialIncrement(saved.getInitialIncrement())
                .auctionResetRequired(auctionFieldChanged)
                .build();
        eventProducer.publishSettingsUpdated(event);

        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id, String userEmail) {
        Tournament t = findAndVerifyOwner(id, userEmail);
        tournamentRepository.delete(t);
        eventProducer.publishDeleted(TournamentDeletedEvent.builder().tournamentId(id).build());
    }

    @Transactional
    public TournamentResponse updateRegistrationConfig(Long id, RegistrationConfigRequest req, String userEmail) {
        Tournament t = findAndVerifyOwner(id, userEmail);
        if (req.getRegRequireLastName() != null) t.setRegRequireLastName(req.getRegRequireLastName());
        if (req.getRegRequireDob() != null) t.setRegRequireDob(req.getRegRequireDob());
        if (req.getRegRequirePhoto() != null) t.setRegRequirePhoto(req.getRegRequirePhoto());
        if (req.getRegRequireMobileNumber() != null) t.setRegRequireMobileNumber(req.getRegRequireMobileNumber());
        if (req.getRegRequireHandedness() != null) t.setRegRequireHandedness(req.getRegRequireHandedness());
        if (req.getRegRequireTshirtSize() != null) t.setRegRequireTshirtSize(req.getRegRequireTshirtSize());
        if (req.getRegRequireTrouserSize() != null) t.setRegRequireTrouserSize(req.getRegRequireTrouserSize());
        if (req.getRegRequireJerseyNumber() != null) t.setRegRequireJerseyNumber(req.getRegRequireJerseyNumber());
        if (req.getRegRequireSleeveType() != null) t.setRegRequireSleeveType(req.getRegRequireSleeveType());
        if (req.getRegRequirePlayerLocation() != null) t.setRegRequirePlayerLocation(req.getRegRequirePlayerLocation());
        if (req.getRegRequireLastSeasonPlayed() != null) t.setRegRequireLastSeasonPlayed(req.getRegRequireLastSeasonPlayed());
        if (req.getRegRequireLastSeasonTeam() != null) t.setRegRequireLastSeasonTeam(req.getRegRequireLastSeasonTeam());
        if (req.getRegRequireBowlingStyle() != null) t.setRegRequireBowlingStyle(req.getRegRequireBowlingStyle());
        return toResponse(tournamentRepository.save(t));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    public Tournament findAndVerifyOwner(Long tournamentId, String userEmail) {
        Tournament t = findById(tournamentId);
        UserResponse user = authServiceClient.getUserByEmail(userEmail);
        if (!t.getCreatedById().equals(user.getId())) {
            throw new AccessDeniedException("You do not own this tournament");
        }
        return t;
    }

    public Tournament findById(Long id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + id));
    }

    private TournamentStatus parseStatus(String s, TournamentStatus def) {
        if (s == null) return def;
        try { return TournamentStatus.valueOf(s.toUpperCase()); } catch (Exception e) { return def; }
    }

    public TournamentResponse toResponse(Tournament t) {
        return TournamentResponse.builder()
                .id(t.getId()).name(t.getName()).date(t.getDate()).sport(t.getSport())
                .totalTeams(t.getTotalTeams()).totalPlayers(t.getTotalPlayers())
                .teamAllowed(t.getTeamAllowed())
                .status(t.getStatus().name())
                .purseAmount(t.getPurseAmount()).playersPerTeam(t.getPlayersPerTeam())
                .basePrice(t.getBasePrice()).initialIncrement(t.getInitialIncrement())
                .logo(t.getLogo())
                .paymentProofRequired(t.getPaymentProofRequired())
                .paymentCollectionNumber(t.getPaymentCollectionNumber())
                .acceptedPaymentMethods(t.getAcceptedPaymentMethods() != null ? t.getAcceptedPaymentMethods().name() : null)
                .paymentAmount(t.getPaymentAmount())
                .playerRegistrationOpen(t.getPlayerRegistrationOpen())
                .canEditAuctionDate(t.getCanEditAuctionDate())
                .createdById(t.getCreatedById())
                .regRequireLastName(t.getRegRequireLastName()).regRequireDob(t.getRegRequireDob())
                .regRequirePhoto(t.getRegRequirePhoto()).regRequireMobileNumber(t.getRegRequireMobileNumber())
                .regRequireHandedness(t.getRegRequireHandedness()).regRequireTshirtSize(t.getRegRequireTshirtSize())
                .regRequireTrouserSize(t.getRegRequireTrouserSize()).regRequireJerseyNumber(t.getRegRequireJerseyNumber())
                .regRequireSleeveType(t.getRegRequireSleeveType()).regRequirePlayerLocation(t.getRegRequirePlayerLocation())
                .regRequireLastSeasonPlayed(t.getRegRequireLastSeasonPlayed()).regRequireLastSeasonTeam(t.getRegRequireLastSeasonTeam())
                .regRequireBowlingStyle(t.getRegRequireBowlingStyle())
                .build();
    }
}

