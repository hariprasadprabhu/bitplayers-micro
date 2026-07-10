package com.auction.tournament.repository;

import com.auction.tournament.entity.Sponsor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SponsorRepository extends JpaRepository<Sponsor, Long> {
    List<Sponsor> findByTournamentId(Long tournamentId);
    void deleteByTournamentId(Long tournamentId);
}

