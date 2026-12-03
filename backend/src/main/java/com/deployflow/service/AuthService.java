
package com.deployflow.service;

import com.deployflow.dto.AuthResponse;
import com.deployflow.dto.LoginRequest;
import com.deployflow.dto.RegisterRequest;
import com.deployflow.entity.User;
import com.deployflow.repository.UserRepository;
import com.deployflow.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwt;

    public AuthService(
            UserRepository users,
            PasswordEncoder encoder,
            AuthenticationManager authManager,
            JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwt = jwt;
    }

    public AuthResponse register(RegisterRequest r) {

        String email = r.email().trim().toLowerCase();

        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        User u = users.save(
                new User(
                        r.fullName().trim(),
                        email,
                        encoder.encode(r.password())
                )
        );

        return new AuthResponse(
                jwt.generate(email),
                "Bearer",
                u.getId(),
                u.getFullName(),
                u.getEmail()
        );
    }

    public AuthResponse login(LoginRequest r) {

        String email = r.email().trim().toLowerCase();

        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            r.password()
                    )
            );
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        User u = users.findByEmail(email).orElseThrow();

        return new AuthResponse(
                jwt.generate(email),
                "Bearer",
                u.getId(),
                u.getFullName(),
                u.getEmail()
        );
    }
}
