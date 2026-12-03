package com.deployflow.dto;
import com.deployflow.entity.Project;
import java.time.Instant;
public record ProjectResponse(Long id,String name,String applicationType,String repositoryUrl,
 String branchName,String status,Instant createdAt) {
 public static ProjectResponse from(Project p){return new ProjectResponse(p.getId(),p.getName(),p.getApplicationType(),p.getRepositoryUrl(),p.getBranchName(),p.getStatus(),p.getCreatedAt());}
}
