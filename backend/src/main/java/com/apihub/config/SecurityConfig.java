package com.apihub.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    /** Deny by default. CSRF is off: access uses bearer tokens; the cookie is SameSite=Strict with an Origin check. */
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/api/v1/health", "/api/v1/marketplace/**", "/gateway/**", "/api/v1/auth/register", "/api/v1/auth/login",
                    "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                .requestMatchers("/api/v1/auth/me", "/api/v1/auth/password", "/api/v1/organizations/**").authenticated()
                .requestMatchers("/api/v1/apis/*/subscribe", "/api/v1/subscriptions/**", "/api/v1/api-keys/**").hasRole("CONSUMER")
                .requestMatchers("/api/v1/apis/**").hasRole("PROVIDER")
                .requestMatchers("/api/v1/analytics/consumer").hasRole("CONSUMER")
                .requestMatchers("/api/v1/analytics/provider").hasRole("PROVIDER")
                .requestMatchers("/api/v1/analytics/admin").hasRole("ADMIN")
                .requestMatchers("/api/v1/analytics/usage", "/api/v1/analytics/performance").authenticated()
                .requestMatchers("/api/v1/notifications/**", "/api/v1/invoices").authenticated()
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
            .build();
    }

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean SecretKey jwtKey(@Value("${app.jwt-secret}") String secret) {
        if (secret.length() < 32 || secret.startsWith("change-me"))
            throw new IllegalStateException("Set JWT_SECRET to at least 32 random characters");
        return new SecretKeySpec(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }

    @Bean JwtDecoder jwtDecoder(SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
