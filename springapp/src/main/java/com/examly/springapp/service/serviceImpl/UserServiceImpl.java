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

import com.examly.springapp.configuration.SecurityConfig;
import com.examly.springapp.dto.LoginRequest;
import com.examly.springapp.dto.LoginResponse;
import com.examly.springapp.dto.PasswordChangeRequest;
import com.examly.springapp.dto.ProfileRequest;
import com.examly.springapp.dto.RegisterRequest;
import com.examly.springapp.dto.UserAccessRequest;
import com.examly.springapp.dto.UserResponse;
import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.Team;
import com.examly.springapp.entity.User;
import com.examly.springapp.exception.ConflictException;
import com.examly.springapp.exception.NotFoundException;
import com.examly.springapp.repository.BidRepo;
import com.examly.springapp.repository.TeamRepo;
import com.examly.springapp.repository.UserRepo;
import com.examly.springapp.service.LoginAttempts;
import com.examly.springapp.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    /** bcrypt cannot hash more than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepo userRepo;
    private final TeamRepo teamRepo;
    private final BidRepo bidRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final LoginAttempts loginAttempts;
    private final Duration tokenLifetime;

    public UserServiceImpl(UserRepo userRepo, TeamRepo teamRepo, BidRepo bidRepo, PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager, JwtEncoder jwtEncoder, LoginAttempts loginAttempts,
            @Value("${app.jwt.lifetime}") Duration tokenLifetime) {
        this.userRepo = userRepo;
        this.teamRepo = teamRepo;
        this.bidRepo = bidRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.loginAttempts = loginAttempts;
        this.tokenLifetime = tokenLifetime;
    }

    @Override
    @Transactional
    public UserResponse registerUser(RegisterRequest request) {
        if (userRepo.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("That username is taken.");
        }
        return UserResponse.of(userRepo.save(new User(request.username(), hash(request.password()), Role.BIDDER)));
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse loginUser(LoginRequest request) {
        loginAttempts.begin(request.username());
        String username = authenticationManager
                .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username(), request.password()))
                .getName();
        loginAttempts.succeeded(request.username());
        return login(findUser(username));
    }

    private LoginResponse login(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                // Not the username: that can change, and could then belong to someone else.
                .subject(user.getUserId().toString())
                .claim(SecurityConfig.LOGIN_VERSION, user.getLoginVersion())
                .issuedAt(now)
                .expiresAt(now.plus(tokenLifetime))
                .build();
        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, UserResponse.of(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(String username) {
        return UserResponse.of(findUser(username));
    }

    private User findUser(String username) {
        return userRepo.findByUsernameIgnoreCase(username).orElseThrow(() -> new NotFoundException("User"));
    }

    private User findUser(Long userId) {
        return userRepo.findById(userId).orElseThrow(() -> new NotFoundException("User"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUser() {
        return userRepo.findAllByOrderByUsername().stream().map(UserResponse::of).toList();
    }

    @Override
    @Transactional
    public UserResponse updateOwnProfile(String username, ProfileRequest request) {
        return updateProfile(findUser(username).getUserId(), request);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, ProfileRequest request) {
        User user = findUser(userId);
        if (userRepo.existsByUsernameIgnoreCaseAndUserIdNot(request.username(), userId)) {
            throw new ConflictException("That username is taken.");
        }
        user.updateDetails(request.username(), request.fullName(), request.email(), request.phone());
        return UserResponse.of(user);
    }

    @Override
    @Transactional
    public LoginResponse changePassword(String username, PasswordChangeRequest request) {
        User user = findUser(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            // Not 401: the website would take that as "your login has expired".
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your current password is not correct.");
        }
        user.changePassword(hash(request.newPassword()));
        return login(user);
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String newPassword, String adminUsername) {
        User user = findUser(userId);
        requireSomeoneElse(user, adminUsername, "Change your own password on your profile page.");
        user.changePassword(hash(newPassword));
        loginAttempts.succeeded(user.getUsername());
    }

    @Override
    @Transactional
    public UserResponse setActive(Long userId, boolean active, String adminUsername) {
        User user = findUser(userId);
        requireSomeoneElse(user, adminUsername, "You cannot disable your own account.");
        if (!active) {
            requireAnotherAdmin(user);
        }
        user.setActive(active);
        return UserResponse.of(user);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId, String adminUsername) {
        User user = findUser(userId);
        requireSomeoneElse(user, adminUsername, "You cannot delete your own account.");
        requireAnotherAdmin(user);
        if (bidRepo.existsByUserUserId(userId)) {
            throw new ConflictException(user.getUsername()
                    + " has placed bids, so is part of the auction history. Disable the account instead.");
        }
        userRepo.delete(user);
    }

    private static void requireSomeoneElse(User user, String adminUsername, String message) {
        if (user.getUsername().equalsIgnoreCase(adminUsername)) {
            throw new ConflictException(message);
        }
    }

    /** There must always be an admin who can log in. */
    private void requireAnotherAdmin(User user) {
        List<User> admins = userRepo.findActiveAdminsForUpdate();
        if (admins.size() == 1 && admins.contains(user)) {
            throw new ConflictException("This is the only admin. Make someone else an admin first.");
        }
    }

    private String hash(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is too long");
        }
        return passwordEncoder.encode(password);
    }

    @Override
    @Transactional
    public UserResponse updateAccess(Long userId, UserAccessRequest request) {
        User user = findUser(userId);
        if (request.role() != Role.ADMIN) {
            requireAnotherAdmin(user);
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
