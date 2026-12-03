package com.iset;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
@Configuration
public class SecurityConfig {

    static final String ISSUER = "urn:buscampus:api";

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService comptes(
            JdbcTemplate db,
            PasswordEncoder encoder,
            @Value("${buscampus.auth.student-password}") String studentPassword,
            @Value("${buscampus.auth.admin-password}") String adminPassword) {
        var etudiant = User.withUsername("etudiant")
            .password(encoder.encode(studentPassword))
            .roles("ETUDIANT")
            .build();

        var admin = User.withUsername("adminbus")
            .password(encoder.encode(adminPassword))
            .roles("BUS_ADMIN")
            .build();

        var comptesDemo = new InMemoryUserDetailsManager(etudiant, admin);

        return identifiant -> {
            String username = identifiant.trim().toLowerCase(Locale.ROOT);

            if (comptesDemo.userExists(username)) {
                return comptesDemo.loadUserByUsername(username);
            }

            return db.query(
                "SELECT username, password_hash FROM compte_etudiant WHERE username = ?",
                (rs, ligne) -> User.withUsername(rs.getString("username"))
                    .password(rs.getString("password_hash"))
                    .roles("ETUDIANT")
                    .build(),
                username
            ).stream().findFirst()
             .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
        };    }

    @Bean
    AuthenticationManager authenticationManager(
            UserDetailsService comptes, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(comptes);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    KeyPair jwtKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    @Bean
    JwtEncoder jwtEncoder(KeyPair keys) {
        var rsa = new RSAKey.Builder((RSAPublicKey) keys.getPublic())
            .privateKey((RSAPrivateKey) keys.getPrivate())
            .build();

        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsa)));
    }

    @Bean
    JwtDecoder jwtDecoder(KeyPair keys) {
        var decoder = NimbusJwtDecoder
            .withPublicKey((RSAPublicKey) keys.getPublic())
            .build();

        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("");

        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);

        return http
            .sessionManagement(s -> s.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS))
            .csrf(c -> c.ignoringRequestMatchers("/api/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/lignes").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/lignes").hasRole("BUS_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/lignes/*").hasRole("BUS_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/lignes/*").hasRole("BUS_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/moi", "/api/lignes/*").authenticated()
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                jwt.jwtAuthenticationConverter(converter)))
            .build();
    }
}