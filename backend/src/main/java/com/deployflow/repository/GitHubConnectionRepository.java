package com.deployflow.repository;
import com.deployflow.entity.GitHubConnection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface GitHubConnectionRepository extends JpaRepository<GitHubConnection,Long> {
    Optional<GitHubConnection> findByUserId(Long userId);
}
