package com.deployflow.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "github_connections", uniqueConstraints = @UniqueConstraint(name="uk_github_connection_user", columnNames="user_id"))
public class GitHubConnection {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private User user;
    @Column(nullable=false, length=100) private String githubLogin;
    @Column(nullable=false, length=200) private String accessTokenEncrypted;
    @Column(length=200) private String refreshTokenEncrypted;
    private Instant tokenExpiresAt;
    @Column(nullable=false) private Instant connectedAt;
    @Column(nullable=false) private Instant updatedAt;
    protected GitHubConnection() {}
    public GitHubConnection(User user,String login,String access,String refresh,Instant expires){this.user=user;this.githubLogin=login;this.accessTokenEncrypted=access;this.refreshTokenEncrypted=refresh;this.tokenExpiresAt=expires;this.connectedAt=Instant.now();this.updatedAt=Instant.now();}
    public void update(String login,String access,String refresh,Instant expires){this.githubLogin=login;this.accessTokenEncrypted=access;this.refreshTokenEncrypted=refresh;this.tokenExpiresAt=expires;this.updatedAt=Instant.now();}
    public Long getId(){return id;} public User getUser(){return user;} public String getGithubLogin(){return githubLogin;} public String getAccessTokenEncrypted(){return accessTokenEncrypted;} public String getRefreshTokenEncrypted(){return refreshTokenEncrypted;} public Instant getTokenExpiresAt(){return tokenExpiresAt;} public Instant getConnectedAt(){return connectedAt;}
}
