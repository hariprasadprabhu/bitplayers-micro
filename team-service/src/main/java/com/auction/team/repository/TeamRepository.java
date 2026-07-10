package com.auction.team.repository;

import com.auction.team.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByTournamentId(Long tournamentId);
    List<Team> findByCreatedById(Long createdById);
    Optional<Team> findByIdAndTournamentId(Long id, Long tournamentId);
    void deleteByTournamentId(Long tournamentId);
    long countByTournamentId(Long tournamentId);
}

