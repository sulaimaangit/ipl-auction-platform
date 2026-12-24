package com.examly.springapp.service;

import java.util.List;

import com.examly.springapp.dto.LoginRequest;
import com.examly.springapp.dto.LoginResponse;
import com.examly.springapp.dto.RegisterRequest;
import com.examly.springapp.dto.UserAccessRequest;
import com.examly.springapp.dto.UserResponse;

public interface UserService {

    /** Creates a bidder without a team; an admin grants anything beyond that. */
    UserResponse registerUser(RegisterRequest request);

    LoginResponse loginUser(LoginRequest request);

    UserResponse getUser(String username);

    List<UserResponse> getAllUser();

    UserResponse updateAccess(Long userId, UserAccessRequest request);
}
