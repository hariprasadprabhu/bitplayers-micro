package com.auction.tournament.repository;

import com.auction.tournament.entity.Tournament;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {
    List<Tournament> findByCreatedById(Long createdById);
}

