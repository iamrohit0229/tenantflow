package com.tenantflow.identity.service;

import com.tenantflow.identity.dto.LoginRequest;
import com.tenantflow.identity.dto.LoginResponse;
import com.tenantflow.identity.dto.RefreshTokenRequest;
import com.tenantflow.identity.dto.RegisterRequest;
import com.tenantflow.identity.dto.UserResponse;
import com.tenantflow.identity.entity.Role;
import com.tenantflow.identity.entity.User;
import com.tenantflow.identity.event.UserRegisteredEvent;
import com.tenantflow.identity.exception.EmailAlreadyExistsException;
import com.tenantflow.identity.exception.InvalidCredentialsException;
import com.tenantflow.identity.exception.UserNotFoundException;
import com.tenantflow.identity.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class IdentityService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final ApplicationEventPublisher applicationEventPublisher;

    public IdentityService(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtService jwtService,
                           RefreshTokenService refreshTokenService,
                           ApplicationEventPublisher applicationEventPublisher) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Transactional
    public UserResponse registerUser(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        // Never trust the client with role selection; promotion is an ADMIN-only action.
        user.setRole(Role.USER);

        User saved = userRepository.save(user);
        // Delivered to Kafka by UserEventListener only once this transaction commits.
        applicationEventPublisher.publishEvent(
                UserRegisteredEvent.of(saved.getId(), saved.getEmail(), saved.getRole().name()));

        return toUserResponse(saved);
    }

    @Transactional
    public UserResponse updateRole(UUID userId, Role role) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        user.setRole(role);
        return toUserResponse(userRepository.save(user));
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }

    public LoginResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (AuthenticationException ex) {
            throw new InvalidCredentialsException();
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(InvalidCredentialsException::new);

        return new LoginResponse(
                jwtService.generateToken(user),
                refreshTokenService.issue(user),
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getEmail(),
                user.getRole().name()
        );
    }

    public LoginResponse refresh(RefreshTokenRequest request) {
        RefreshTokenService.RotationResult rotated = refreshTokenService.rotate(request.getRefreshToken());

        return new LoginResponse(
                jwtService.generateToken(rotated.user()),
                rotated.rawToken(),
                "Bearer",
                jwtService.getExpirationSeconds(),
                rotated.user().getEmail(),
                rotated.user().getRole().name()
        );
    }

    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.getRefreshToken());
    }
}
