package com.auction.tournament.service;

import com.auction.tournament.dto.request.IncrementRuleRequest;
import com.auction.tournament.dto.response.IncrementRuleResponse;
import com.auction.tournament.entity.IncrementRule;
import com.auction.tournament.repository.IncrementRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IncrementRuleService {

    private final IncrementRuleRepository repo;
    private final TournamentService tournamentService;

    public List<IncrementRuleResponse> getAll(Long tournamentId, String userEmail) {
        tournamentService.findAndVerifyOwner(tournamentId, userEmail);
        return repo.findByTournamentId(tournamentId).stream().map(this::toResponse).toList();
    }

    public IncrementRuleResponse create(Long tournamentId, IncrementRuleRequest req, String userEmail) {
        tournamentService.findAndVerifyOwner(tournamentId, userEmail);
        IncrementRule rule = IncrementRule.builder()
                .fromAmount(req.getFromAmount()).toAmount(req.getToAmount())
                .incrementBy(req.getIncrementBy()).tournamentId(tournamentId).build();
        return toResponse(repo.save(rule));
    }

    public IncrementRuleResponse update(Long id, IncrementRuleRequest req, String userEmail) {
        IncrementRule rule = repo.findById(id)
                .orElseThrow(() -> new com.auction.tournament.exception.ResourceNotFoundException("Increment rule not found: " + id));
        tournamentService.findAndVerifyOwner(rule.getTournamentId(), userEmail);
        rule.setFromAmount(req.getFromAmount());
        rule.setToAmount(req.getToAmount());
        rule.setIncrementBy(req.getIncrementBy());
        return toResponse(repo.save(rule));
    }

    @Transactional
    public void delete(Long id, String userEmail) {
        IncrementRule rule = repo.findById(id)
                .orElseThrow(() -> new com.auction.tournament.exception.ResourceNotFoundException("Increment rule not found: " + id));
        tournamentService.findAndVerifyOwner(rule.getTournamentId(), userEmail);
        repo.delete(rule);
    }

    @Transactional
    public List<IncrementRuleResponse> replaceAll(Long tournamentId, List<IncrementRuleRequest> reqs, String userEmail) {
        tournamentService.findAndVerifyOwner(tournamentId, userEmail);
        repo.deleteByTournamentId(tournamentId);
        return reqs.stream().map(req -> create(tournamentId, req, userEmail)).toList();
    }

    private IncrementRuleResponse toResponse(IncrementRule r) {
        return IncrementRuleResponse.builder()
                .id(r.getId()).fromAmount(r.getFromAmount())
                .toAmount(r.getToAmount()).incrementBy(r.getIncrementBy())
                .tournamentId(r.getTournamentId()).build();
    }
}

