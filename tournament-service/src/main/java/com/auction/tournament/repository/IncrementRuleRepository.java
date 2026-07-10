package com.auction.tournament.repository;

import com.auction.tournament.entity.IncrementRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IncrementRuleRepository extends JpaRepository<IncrementRule, Long> {
    List<IncrementRule> findByTournamentId(Long tournamentId);
    void deleteByTournamentId(Long tournamentId);
}

