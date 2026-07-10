package com.auction.team.repository;

import com.auction.team.entity.TeamPurse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface TeamPurseRepository extends JpaRepository<TeamPurse, Long> {
    Optional<TeamPurse> findByTeamIdAndTournamentId(Long teamId, Long tournamentId);
    List<TeamPurse> findByTournamentId(Long tournamentId);
    List<TeamPurse> findByTeamId(Long teamId);

    @Query("SELECT tp FROM TeamPurse tp WHERE tp.tournamentId = :tournamentId ORDER BY tp.teamId ASC")
    List<TeamPurse> findByTournamentIdOrderByTeamId(Long tournamentId);

    void deleteByTeamIdAndTournamentId(Long teamId, Long tournamentId);
    void deleteByTournamentId(Long tournamentId);
    void deleteByTeamId(Long teamId);
}

