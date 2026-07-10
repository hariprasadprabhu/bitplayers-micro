package com.auction.player.repository;

import com.auction.player.entity.Player;
import com.auction.player.enums.PlayerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByTournamentId(Long tournamentId);
    List<Player> findByTournamentIdAndStatus(Long tournamentId, PlayerStatus status);
    void deleteByTournamentId(Long tournamentId);
    long countByTournamentId(Long tournamentId);

    @Modifying
    @Query("UPDATE Player p SET p.status = :status WHERE p.id = :id")
    void updateStatusById(@Param("id") Long id, @Param("status") PlayerStatus status);

    @Modifying
    @Query("UPDATE Player p SET p.status = :status WHERE p.id IN :ids")
    void updateStatusByIds(@Param("ids") List<Long> ids, @Param("status") PlayerStatus status);
}

