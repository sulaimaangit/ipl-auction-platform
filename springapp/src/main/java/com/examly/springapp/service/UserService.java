package com.examly.springapp.service;

import java.util.List;

import com.examly.springapp.dto.LoginRequest;
import com.examly.springapp.dto.LoginResponse;
import com.examly.springapp.dto.PasswordChangeRequest;
import com.examly.springapp.dto.ProfileRequest;
import com.examly.springapp.dto.RegisterRequest;
import com.examly.springapp.dto.UserAccessRequest;
import com.examly.springapp.dto.UserResponse;

public interface UserService {

    /** Creates a bidder without a team; an admin grants anything beyond that. */
    UserResponse registerUser(RegisterRequest request);

    LoginResponse loginUser(LoginRequest request);

    UserResponse getUser(String username);

    List<UserResponse> getAllUser();

    UserResponse updateOwnProfile(String username, ProfileRequest request);

    /** For admins, on behalf of someone else. */
    UserResponse updateProfile(Long userId, ProfileRequest request);

    /** Ends all other logins of this user; the result is a new one for the browser that asked. */
    LoginResponse changePassword(String username, PasswordChangeRequest request);

    /** For admins, when someone has forgotten their password. Ends all logins of that user. */
    void resetPassword(Long userId, String newPassword, String adminUsername);

    UserResponse setActive(Long userId, boolean active, String adminUsername);

    /** Only for users who never placed a bid; the others can be disabled. */
    void deleteUser(Long userId, String adminUsername);

    UserResponse updateAccess(Long userId, UserAccessRequest request);
}
