package com.examly.springapp.service.serviceImpl;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examly.springapp.dto.LoginRequest;
import com.examly.springapp.dto.LoginResponse;
import com.examly.springapp.dto.RegisterRequest;
import com.examly.springapp.dto.UserAccessRequest;
import com.examly.springapp.dto.UserResponse;
import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.Team;
import com.examly.springapp.entity.User;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.repository.UserRepo;
import com.examly.springapp.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    /** bcrypt cannot hash more than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepo userRepo;
    private final TeamRepo teamRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenLifetime;

    public UserServiceImpl(UserRepo userRepo, TeamRepo teamRepo, PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
            @Value("${app.jwt.lifetime}") Duration tokenLifetime) {
        this.userRepo = userRepo;
        this.teamRepo = teamRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.tokenLifetime = tokenLifetime;
    }

    @Override
    @Transactional
    public UserResponse registerUser(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is too long");
        }
        if (userRepo.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("That username is taken.");
        }
        String hash = passwordEncoder.encode(request.password());
        return UserResponse.of(userRepo.save(new User(request.username(), hash, Role.BIDDER)));
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse loginUser(LoginRequest request) {
        String username = authenticationManager
                .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username(), request.password()))
                .getName();

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plus(tokenLifetime))
                .build();
        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, getUser(username));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .map(UserResponse::of)
                .orElseThrow(() -> new NotFoundException("User"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUser() {
        return userRepo.findAllByOrderByUsername().stream().map(UserResponse::of).toList();
    }

    @Override
    @Transactional
    public UserResponse updateAccess(Long userId, UserAccessRequest request) {
        User user = userRepo.findById(userId).orElseThrow(() -> new NotFoundException("User"));
        if (user.getRole() == Role.ADMIN && request.role() != Role.ADMIN && userRepo.countByRole(Role.ADMIN) == 1) {
            throw new ConflictException("This is the only admin. Make someone else an admin first.");
        }
        Team team = null;
        if (request.role() == Role.BIDDER && request.teamId() != null) {
            team = teamRepo.findById(request.teamId()).orElseThrow(() -> new NotFoundException("Team"));
        }
        user.setRole(request.role());
        user.setTeam(team);
        return UserResponse.of(user);
    }
}
