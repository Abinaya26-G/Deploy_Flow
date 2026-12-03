package com.deployflow.service;

import com.deployflow.dto.*;
import com.deployflow.entity.*;
import com.deployflow.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
public class GitHubOAuthService {
    private final UserRepository users; private final GitHubOAuthStateRepository states; private final GitHubConnectionRepository connections; private final TokenEncryptionService encryption; private final RestClient http;
    private final String clientId, clientSecret, redirectUri, frontendUrl; private final SecureRandom random=new SecureRandom();
    public GitHubOAuthService(UserRepository users, GitHubOAuthStateRepository states, GitHubConnectionRepository connections, TokenEncryptionService encryption, RestClient.Builder builder,
      @Value("${github.oauth.client-id}") String clientId,@Value("${github.oauth.client-secret}") String clientSecret,@Value("${github.oauth.redirect-uri}") String redirectUri,@Value("${app.cors.allowed-origin}") String frontendUrl){
        this.users=users;this.states=states;this.connections=connections;this.encryption=encryption;this.http=builder.build();this.clientId=clientId;this.clientSecret=clientSecret;this.redirectUri=redirectUri;this.frontendUrl=frontendUrl;
    }
    @Transactional
    public GitHubConnectResponse start(String email){
        User user=users.findByEmail(email).orElseThrow(()->new IllegalArgumentException("Authenticated user was not found"));
        byte[] bytes=new byte[32];random.nextBytes(bytes);String state=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        states.deleteAll(states.findAll().stream().filter(s->s.getExpiresAt().isBefore(Instant.now())).toList());
        states.save(new GitHubOAuthState(state,user,Instant.now().plusSeconds(600)));
        String url=UriComponentsBuilder.fromUriString("https://github.com/login/oauth/authorize").queryParam("client_id",clientId).queryParam("redirect_uri",redirectUri).queryParam("scope","repo read:user").queryParam("state",state).build().encode().toUriString();
        return new GitHubConnectResponse(url);
    }
    @Transactional
    public String complete(String code,String state){
        GitHubOAuthState pending=states.findById(state).orElseThrow(()->new IllegalArgumentException("Invalid or expired GitHub authorization state. Please try again."));
        states.delete(pending);
        if(pending.getExpiresAt().isBefore(Instant.now())) throw new IllegalArgumentException("GitHub authorization expired. Please try again.");
        Map token=http.post().uri("https://github.com/login/oauth/access_token").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).body(Map.of("client_id",clientId,"client_secret",clientSecret,"code",code,"redirect_uri",redirectUri)).retrieve().body(Map.class);
        if(token==null || token.get("access_token")==null) throw new IllegalStateException("GitHub did not return an access token.");
        String access=(String)token.get("access_token"); String refresh=(String)token.get("refresh_token");
        Map profile=http.get().uri("https://api.github.com/user").header("Authorization","Bearer "+access).header("Accept","application/vnd.github+json").retrieve().body(Map.class);
        String login=String.valueOf(profile.get("login"));
        Number expiresIn=(Number)token.get("expires_in"); Instant expires=expiresIn==null?null:Instant.now().plusSeconds(expiresIn.longValue());
        GitHubConnection connection=connections.findByUserId(pending.getUser().getId()).orElse(null);
        if(connection==null) connections.save(new GitHubConnection(pending.getUser(),login,encryption.encrypt(access),encryption.encrypt(refresh),expires));
        else connection.update(login,encryption.encrypt(access),encryption.encrypt(refresh),expires);
        return frontendUrl+"/?github=connected";
    }
    @Transactional(readOnly=true)
    public GitHubConnectionResponse status(String email){
        User user=users.findByEmail(email).orElseThrow(); return connections.findByUserId(user.getId()).map(c->new GitHubConnectionResponse(true,c.getGithubLogin(),c.getConnectedAt(),c.getTokenExpiresAt())).orElse(new GitHubConnectionResponse(false,null,null,null));
    }
    @Transactional
    public List<GitHubRepositoryResponse> repositories(String email){
        User user=users.findByEmail(email).orElseThrow(); GitHubConnection c=connections.findByUserId(user.getId()).orElseThrow(()->new IllegalStateException("Connect your GitHub account first."));
        String token=validAccessToken(c);
        List<Map> data=http.get().uri("https://api.github.com/user/repos?per_page=100&sort=updated&affiliation=owner,collaborator,organization_member").header("Authorization","Bearer "+token).header("Accept","application/vnd.github+json").retrieve().body(List.class);
        if(data==null)return List.of(); return data.stream().map(r->new GitHubRepositoryResponse(((Number)r.get("id")).longValue(),(String)r.get("name"),(String)r.get("full_name"),(String)r.get("html_url"),(String)r.get("description"),Boolean.TRUE.equals(r.get("private")),(String)r.get("default_branch"),String.valueOf(r.get("updated_at")))).toList();
    }

@Transactional
public List<GitHubBranchResponse> branches(
        String email,
        String owner,
        String repo
) {
    User user = users.findByEmail(email)
            .orElseThrow();

    GitHubConnection connection = connections
            .findByUserId(user.getId())
            .orElseThrow(() -> new IllegalStateException(
                    "Connect your GitHub account first."
            ));

    String token = validAccessToken(connection);

    List<Map> data = http.get()
            .uri(
                "https://api.github.com/repos/{owner}/{repo}/branches?per_page=100",
                owner,
                repo
            )
            .header("Authorization", "Bearer " + token)
            .header("Accept", "application/vnd.github+json")
            .retrieve()
            .body(List.class);

    if (data == null) {
        return List.of();
    }

    return data.stream()
            .map(branch -> new GitHubBranchResponse(
                    (String) branch.get("name"),
                    Boolean.TRUE.equals(branch.get("protected"))
            ))
            .toList();
}

@Transactional
public byte[] downloadRepositoryArchive(
        String email,
        String owner,
        String repo,
        String branch
) {
    User user = users.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Authenticated user not found"
            ));

    GitHubConnection connection = connections
            .findByUserId(user.getId())
            .orElseThrow(() -> new IllegalStateException(
                    "Connect your GitHub account first."
            ));

    String token = validAccessToken(connection);

    byte[] archive = http.get()
            .uri(
                "https://api.github.com/repos/{owner}/{repo}/zipball/{branch}",
                owner,
                repo,
                branch
            )
            .header("Authorization", "Bearer " + token)
            .header("Accept", "application/vnd.github+json")
            .retrieve()
            .body(byte[].class);

    if (archive == null || archive.length == 0) {
        throw new IllegalStateException(
                "GitHub repository download returned an empty file."
        );
    }

    if (archive.length > 100 * 1024 * 1024) {
        throw new IllegalStateException(
                "Repository archive exceeds the 100 MB limit."
        );
    }

    return archive;
}

    private String validAccessToken(GitHubConnection connection){
        if(connection.getTokenExpiresAt()==null || connection.getTokenExpiresAt().isAfter(Instant.now().plusSeconds(120))) return encryption.decrypt(connection.getAccessTokenEncrypted());
        String refresh=encryption.decrypt(connection.getRefreshTokenEncrypted());
        if(refresh==null) throw new IllegalStateException("GitHub access token expired. Please reconnect your GitHub account.");
        Map refreshed=http.post().uri("https://github.com/login/oauth/access_token").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
          .body(Map.of("client_id",clientId,"client_secret",clientSecret,"grant_type","refresh_token","refresh_token",refresh)).retrieve().body(Map.class);
        if(refreshed==null || refreshed.get("access_token")==null) throw new IllegalStateException("Could not refresh GitHub access. Please reconnect your GitHub account.");
        String newAccess=(String)refreshed.get("access_token"); String newRefresh=(String)refreshed.get("refresh_token");
        Number seconds=(Number)refreshed.get("expires_in"); Instant expires=seconds==null?null:Instant.now().plusSeconds(seconds.longValue());
        connection.update(connection.getGithubLogin(),encryption.encrypt(newAccess),encryption.encrypt(newRefresh),expires);
        return newAccess;
    }
    @Transactional
    public void disconnect(String email){User user=users.findByEmail(email).orElseThrow();connections.findByUserId(user.getId()).ifPresent(connections::delete);}
    public String getFrontendUrl(){return frontendUrl;}
}
