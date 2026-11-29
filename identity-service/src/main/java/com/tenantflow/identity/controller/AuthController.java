package com.tenantflow.identity.controller;

import com.tenantflow.identity.dto.ApiResponse;
import com.tenantflow.identity.dto.LoginRequest;
import com.tenantflow.identity.dto.LoginResponse;
import com.tenantflow.identity.dto.RefreshTokenRequest;
import com.tenantflow.identity.dto.RegisterRequest;
import com.tenantflow.identity.dto.UserResponse;
import com.tenantflow.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IdentityService identityService;

    public AuthController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        UserResponse user = identityService.registerUser(request);
        ApiResponse<UserResponse> response = new ApiResponse<>(
                HttpStatus.CREATED.value(),
                "User registered successfully",
                user
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        LoginResponse login = identityService.login(request);
        ApiResponse<LoginResponse> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Login successful",
                login
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        LoginResponse refreshed = identityService.refresh(request);
        ApiResponse<LoginResponse> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Token refreshed successfully",
                refreshed
        );
        return ResponseEntity.ok(response);
    }

    // Always 200, even for an unknown token, so callers cannot probe which tokens exist.
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request) {
        identityService.logout(request);
        ApiResponse<Void> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "Logged out successfully",
                null
        );
        return ResponseEntity.ok(response);
    }
}
