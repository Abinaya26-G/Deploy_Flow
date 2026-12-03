package com.deployflow.repository;
import com.deployflow.entity.GitHubOAuthState;
import org.springframework.data.jpa.repository.JpaRepository;
public interface GitHubOAuthStateRepository extends JpaRepository<GitHubOAuthState,String> {}
