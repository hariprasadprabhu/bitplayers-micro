package com.auction.auctionsvc.repository;

import com.auction.auctionsvc.entity.AuctionPlayer;
import com.auction.auctionsvc.enums.AuctionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AuctionPlayerRepository extends JpaRepository<AuctionPlayer, Long> {

    List<AuctionPlayer> findByTournamentIdOrderBySortOrder(Long tournamentId);

    List<AuctionPlayer> findByTournamentId(Long tournamentId);

    List<AuctionPlayer> findByTournamentIdAndAuctionStatus(Long tournamentId, AuctionStatus status);

    List<AuctionPlayer> findByPlayerId(Long playerId);

    boolean existsByPlayerIdAndTournamentId(Long playerId, Long tournamentId);

    @Query("SELECT COALESCE(MAX(ap.sortOrder), 0) FROM AuctionPlayer ap WHERE ap.tournamentId = :tid")
    int findMaxSortOrderByTournamentId(@Param("tid") Long tournamentId);

    @Modifying
    @Query("DELETE FROM AuctionPlayer ap WHERE ap.tournamentId = :tid")
    void deleteAllByTournamentId(@Param("tid") Long tournamentId);

    @Modifying
    @Query("DELETE FROM AuctionPlayer ap WHERE ap.playerId = :playerId")
    void deleteByPlayerId(@Param("playerId") Long playerId);

    Optional<AuctionPlayer> findByIdAndTournamentId(Long id, Long tournamentId);
}

