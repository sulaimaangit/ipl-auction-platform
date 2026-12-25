package com.examly.springapp.configuration;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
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
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import com.examly.springapp.entity.User;
import com.examly.springapp.repository.UserRepo;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** The claim in a login token with {@link User#getLoginVersion()}. */
    public static final String LOGIN_VERSION = "ver";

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
                // The user is read from the database on every request, not from the token,
                // so a new role, a disabled account or a new password applies immediately.
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(token ->
                        findUser(userRepo, token.getSubject())
                                .filter(user -> user.isActive() && isCurrent(token, user))
                                .map(user -> new JwtAuthenticationToken(token,
                                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())),
                                        user.getUsername()))
                                .orElseThrow(() -> new InvalidBearerTokenException("No longer valid")))))
                .build();
    }

    private static Optional<User> findUser(UserRepo userRepo, String tokenSubject) {
        try {
            return userRepo.findById(Long.valueOf(tokenSubject));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** False when the password has changed since this login. */
    private static boolean isCurrent(Jwt token, User user) {
        return token.getClaim(LOGIN_VERSION) instanceof Number version && version.intValue() == user.getLoginVersion();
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
                        .disabled(!user.isActive())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    /** Used by the login endpoint. */
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        // Normally "disabled" comes before the password check, which tells anyone who asks that the account exists.
        provider.setPreAuthenticationChecks(user -> { });
        provider.setPostAuthenticationChecks(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Disabled");
            }
        });
        return new ProviderManager(provider);
    }
}
