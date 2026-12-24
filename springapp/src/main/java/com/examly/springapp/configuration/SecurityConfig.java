package com.examly.springapp.configuration;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import com.examly.springapp.entity.User;
import com.examly.springapp.repository.UserRepo;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] STAFF = {"ORGANIZER", "ADMIN"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepo userRepo) throws Exception {
        return http
                .cors(withDefaults())
                // Safe to disable: requests are authorised by a header, never by a cookie.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        // Continuations of requests that were already authorised (live stream, error page).
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/user/register", "/api/user/login").permitAll()
                        .requestMatchers("/api/test/**").permitAll()
                        .requestMatchers("/api/user/me", "/api/user/me/password").authenticated()
                        .requestMatchers("/api/user/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/team/**", "/api/player/**").authenticated()
                        .requestMatchers("/api/team/**", "/api/player/**").hasRole("ADMIN")
                        .requestMatchers("/api/organizer/**").hasAnyRole(STAFF)
                        .requestMatchers(HttpMethod.GET, "/api/auction/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/auction/*/bids").hasRole("BIDDER")
                        .requestMatchers("/api/auction/**").hasAnyRole(STAFF)
                        .anyRequest().denyAll())
                // The role is read from the database on every request, not from the token,
                // so a change made by an admin applies immediately.
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(token ->
                        findUser(userRepo, token.getSubject())
                                .map(user -> new JwtAuthenticationToken(token,
                                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())),
                                        user.getUsername()))
                                .orElseThrow(() -> new InvalidBearerTokenException("Unknown user")))))
                .build();
    }

    private static Optional<User> findUser(UserRepo userRepo, String tokenSubject) {
        try {
            return userRepo.findById(Long.valueOf(tokenSubject));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepo userRepo) {
        return username -> userRepo.findByUsernameIgnoreCase(username)
                .map(user -> org.springframework.security.core.userdetails.User
                        .withUsername(user.getUsername())
                        .password(user.getPassword())
                        .roles(user.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    /** Used by the login endpoint. */
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}
