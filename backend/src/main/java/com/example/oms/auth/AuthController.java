package com.example.oms.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    public record Credentials(@Email @NotBlank String email, @Size(min = 8, max = 72) @NotNull String password) {}
    public record Token(String token, String email, String role) {}

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public Token register(@Valid @RequestBody Credentials c) {
        String email = c.email().toLowerCase();
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        return token(users.save(new AppUser(email, passwords.encode(c.password()), "USER")));
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Credentials c) {
        return users.findByEmail(c.email().toLowerCase())
            .filter(u -> passwords.matches(c.password(), u.getPasswordHash()))
            .map(this::token)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
    }

    private Token token(AppUser u) {
        var claims = JwtClaimsSet.builder().subject(u.getEmail()).claim("role", u.getRole())
            .issuedAt(Instant.now()).expiresAt(Instant.now().plus(2, ChronoUnit.HOURS)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Token(jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), u.getEmail(), u.getRole());
    }
}
