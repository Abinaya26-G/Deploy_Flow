package com.deployflow.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "github_oauth_states", indexes = @Index(name = "idx_github_state_expires", columnList = "expiresAt"))
public class GitHubOAuthState {
    @Id @Column(length = 100) private String state;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(nullable = false) private Instant expiresAt;
    protected GitHubOAuthState() {}
    public GitHubOAuthState(String state, User user, Instant expiresAt) { this.state=state; this.user=user; this.expiresAt=expiresAt; }
    public String getState(){return state;} public User getUser(){return user;} public Instant getExpiresAt(){return expiresAt;}
}
