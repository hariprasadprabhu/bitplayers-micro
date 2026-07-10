package com.auction.team.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "teams")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Team {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String teamNumber;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String ownerName;

    private String mobileNumber;
    private String logo;

    /** tournament-service tournament ID — stored as plain Long (no JPA join) */
    @Column(nullable = false)
    private Long tournamentId;

    /** ID of the user who owns the tournament (from auth-service) */
    @Column(nullable = false)
    private Long createdById;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }
}

