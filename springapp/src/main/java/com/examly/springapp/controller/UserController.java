package com.examly.springapp.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.examly.springapp.dto.ActiveRequest;
import com.examly.springapp.dto.LoginRequest;
import com.examly.springapp.dto.LoginResponse;
import com.examly.springapp.dto.NewPasswordRequest;
import com.examly.springapp.dto.PasswordChangeRequest;
import com.examly.springapp.dto.ProfileRequest;
import com.examly.springapp.dto.RegisterRequest;
import com.examly.springapp.dto.UserAccessRequest;
import com.examly.springapp.dto.UserResponse;
import com.examly.springapp.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerUser(@Valid @RequestBody RegisterRequest request) {
        return userService.registerUser(request);
    }

    @PostMapping("/login")
    public LoginResponse loginUser(@Valid @RequestBody LoginRequest request) {
        return userService.loginUser(request);
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal principal) {
        return userService.getUser(principal.getName());
    }

    @PutMapping("/me")
    public UserResponse updateOwnProfile(@Valid @RequestBody ProfileRequest request, Principal principal) {
        return userService.updateOwnProfile(principal.getName(), request);
    }

    @PutMapping("/me/password")
    public LoginResponse changePassword(@Valid @RequestBody PasswordChangeRequest request, Principal principal) {
        return userService.changePassword(principal.getName(), request);
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userService.getAllUser();
    }

    @PutMapping("/{userId}/profile")
    public UserResponse updateProfile(@PathVariable Long userId, @Valid @RequestBody ProfileRequest request) {
        return userService.updateProfile(userId, request);
    }

    @PutMapping("/{userId}/access")
    public UserResponse updateAccess(@PathVariable Long userId, @Valid @RequestBody UserAccessRequest request) {
        return userService.updateAccess(userId, request);
    }

    @PutMapping("/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long userId, @Valid @RequestBody NewPasswordRequest request,
            Principal principal) {
        userService.resetPassword(userId, request.newPassword(), principal.getName());
    }

    @PutMapping("/{userId}/active")
    public UserResponse setActive(@PathVariable Long userId, @Valid @RequestBody ActiveRequest request,
            Principal principal) {
        return userService.setActive(userId, request.active(), principal.getName());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long userId, Principal principal) {
        userService.deleteUser(userId, principal.getName());
    }
}
