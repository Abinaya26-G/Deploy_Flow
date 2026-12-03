
package com.deployflow.repository;

import com.deployflow.entity.ProjectBuildConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectBuildConfigRepository
        extends JpaRepository<ProjectBuildConfig, Long> {

    Optional<ProjectBuildConfig> findByProjectId(Long projectId);
}
