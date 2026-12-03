package com.deployflow.controller;

import com.deployflow.dto.*;
import com.deployflow.service.GitHubOAuthService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/github")
public class GitHubController {
    private final GitHubOAuthService service;
    public GitHubController(GitHubOAuthService service){this.service=service;}
    @PostMapping("/oauth/start") public GitHubConnectResponse start(Authentication auth){return service.start(auth.getName());}
    @GetMapping("/callback") public void callback(@RequestParam(required=false) String code,@RequestParam(required=false) String state,@RequestParam(required=false) String error,HttpServletResponse response)throws IOException{
        try { if(error!=null) throw new IllegalArgumentException("GitHub authorization was cancelled."); if(code==null||state==null) throw new IllegalArgumentException("Missing GitHub authorization code or state."); response.sendRedirect(service.complete(code,state)); }
        catch(Exception ex){response.sendRedirect(service.getFrontendUrl()+"/?github=error");}
    }
    @GetMapping("/status") public GitHubConnectionResponse status(Authentication auth){return service.status(auth.getName());}
    @GetMapping("/repositories") public List<GitHubRepositoryResponse> repositories(Authentication auth){return service.repositories(auth.getName());}

@GetMapping("/repositories/branches")
public List<GitHubBranchResponse> branches(
        Authentication auth,
        @RequestParam String owner,
        @RequestParam String repo
) {
    return service.branches(auth.getName(), owner, repo);
}

    @DeleteMapping("/connection") public ResponseEntity<Void> disconnect(Authentication auth){service.disconnect(auth.getName());return ResponseEntity.noContent().build();}
}
