package com.auction.auth.service;

import com.auction.auth.dto.request.*;
import com.auction.auth.dto.response.*;
import com.auction.auth.entity.User;
import com.auction.auth.enums.Role;
import com.auction.auth.exception.ResourceNotFoundException;
import com.auction.auth.repository.UserRepository;
import com.auction.auth.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    public UserResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new IllegalArgumentException("Email already in use: " + req.getEmail());
        }
        User user = User.builder()
                .name(req.getName()).email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .phoneCountryCode(req.getPhoneCountryCode())
                .phoneNumber(req.getPhoneNumber())
                .organisation(req.getOrganisation())
                .sport(req.getSport())
                .numberOfTeams(req.getNumberOfTeams())
                .role(Role.ADMIN)
                .build();
        User saved = userRepository.save(user);
        return toUserResponse(saved);
    }

    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String token = jwtUtils.generateToken(
                userDetailsService.loadUserByUsername(user.getEmail()));
        return buildAuthResponse(user, token);
    }

    public AuthResponse refresh(String expiredToken) {
        String email = jwtUtils.extractUsernameIgnoreExpiry(expiredToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        String token = jwtUtils.generateToken(
                userDetailsService.loadUserByUsername(email));
        return buildAuthResponse(user, token);
    }

    public AuthResponse generateAuthResponse(User user) {
        String token = jwtUtils.generateToken(
                userDetailsService.loadUserByUsername(user.getEmail()));
        return buildAuthResponse(user, token);
    }

    /** Internal endpoint used by other services to look up a user by email */
    public UserResponse getUserByEmail(String email) {
        return toUserResponse(userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email)));
    }

    public User getUserEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
                .token(token).type("Bearer")
                .id(user.getId()).name(user.getName())
                .email(user.getEmail()).role(user.getRole().name())
                .emailVerified(user.isEmailVerified())
                .build();
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId()).name(user.getName())
                .email(user.getEmail()).role(user.getRole().name())
                .emailVerified(user.isEmailVerified())
                .organisation(user.getOrganisation())
                .sport(user.getSport())
                .build();
    }
}

