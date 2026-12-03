package com.iset;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import jakarta.validation.constraints.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record LoginRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 200) String password
    ) {}
    public record RegisterRequest(
    	    @NotBlank
    	    @Pattern(regexp = "[a-zA-Z0-9._-]{3,40}")
    	    String username,

    	    @NotBlank
    	    @Size(min = 8, max = 72)
    	    String password
    	) {}

    public record LoginResponse(String token) {}

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder encoder;
    private final JdbcTemplate db;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtEncoder encoder,
            JdbcTemplate db,
            PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.encoder = encoder;
        this.db = db;
        this.passwordEncoder = passwordEncoder;
    }
    
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody RegisterRequest demande) {
        String username = demande.username().toLowerCase(Locale.ROOT);

        if (username.equals("adminbus") || username.equals("etudiant")) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cet identifiant est déjà utilisé."
            );
        }

        if (demande.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Le mot de passe est trop long."
            );
        }

        String hash = passwordEncoder.encode(demande.password());

        try {
            db.update(
                "INSERT INTO compte_etudiant (username, password_hash) VALUES (?, ?)",
                username, hash
            );
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cet identifiant est déjà utilisé."
            );
        }

        return login(new LoginRequest(username, demande.password()));
    }
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest demande) {
        var identifiants = UsernamePasswordAuthenticationToken.unauthenticated(
            demande.username().trim(), demande.password()
        );

        try {
            var utilisateur = authenticationManager.authenticate(identifiants);
            var maintenant = Instant.now();

            var roles = utilisateur.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

            var claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(utilisateur.getName())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(30, ChronoUnit.MINUTES))
                .claim("roles", roles)
                .build();

            String token = encoder.encode(JwtEncoderParameters.from(claims))
                .getTokenValue();

            return new LoginResponse(token);
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Identifiant ou mot de passe incorrect."
            );
        }
    }
}