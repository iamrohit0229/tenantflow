package com.tenantflow.identity.controller;

import com.tenantflow.identity.dto.ApiResponse;
import com.tenantflow.identity.dto.UpdateRoleRequest;
import com.tenantflow.identity.dto.UserResponse;
import com.tenantflow.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

// Lives under /api/auth so the existing gateway route reaches it.
@RestController
@RequestMapping("/api/auth/users")
public class UserController {

    private final IdentityService identityService;

    public UserController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest request) {
        UserResponse user = identityService.updateRole(id, request.getRole());
        ApiResponse<UserResponse> response = new ApiResponse<>(
                HttpStatus.OK.value(),
                "User role updated successfully",
                user
        );
        return ResponseEntity.ok(response);
    }
}
