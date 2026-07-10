package com.auction.tournament.service;

import com.auction.tournament.dto.request.SponsorRequest;
import com.auction.tournament.dto.response.SponsorResponse;
import com.auction.tournament.entity.Sponsor;
import com.auction.tournament.exception.ResourceNotFoundException;
import com.auction.tournament.repository.SponsorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SponsorService {

    private final SponsorRepository repo;
    private final TournamentService tournamentService;

    public List<SponsorResponse> getAll(Long tournamentId, String userEmail) {
        tournamentService.findAndVerifyOwner(tournamentId, userEmail);
        return repo.findByTournamentId(tournamentId).stream().map(this::toResponse).toList();
    }

    public SponsorResponse create(Long tournamentId, SponsorRequest req, String userEmail) {
        tournamentService.findAndVerifyOwner(tournamentId, userEmail);
        Sponsor s = Sponsor.builder().name(req.getName()).personName(req.getPersonName())
                .personImageUrl(req.getPersonImageUrl()).tournamentId(tournamentId).build();
        return toResponse(repo.save(s));
    }

    public SponsorResponse update(Long id, SponsorRequest req, String userEmail) {
        Sponsor s = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sponsor not found: " + id));
        tournamentService.findAndVerifyOwner(s.getTournamentId(), userEmail);
        s.setName(req.getName()); s.setPersonName(req.getPersonName());
        if (req.getPersonImageUrl() != null) s.setPersonImageUrl(req.getPersonImageUrl());
        return toResponse(repo.save(s));
    }

    @Transactional
    public void delete(Long id, String userEmail) {
        Sponsor s = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sponsor not found: " + id));
        tournamentService.findAndVerifyOwner(s.getTournamentId(), userEmail);
        repo.delete(s);
    }

    private SponsorResponse toResponse(Sponsor s) {
        return SponsorResponse.builder().id(s.getId()).name(s.getName())
                .personName(s.getPersonName()).personImageUrl(s.getPersonImageUrl())
                .tournamentId(s.getTournamentId()).build();
    }
}

