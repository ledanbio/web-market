package com.webshop.auth.service;

import com.webshop.auth.dto.*;
import com.webshop.auth.entity.RefreshToken;
import com.webshop.auth.entity.User;
import com.webshop.auth.exception.ResourceNotFoundException;
import com.webshop.auth.repository.RefreshTokenRepository;
import com.webshop.auth.repository.UserRepository;
import com.webshop.auth.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request, String ipAddress, String userAgent) {
        if (userRepository.existsByPhone(normalizePhone(request.getPhone()))) {
            throw new IllegalArgumentException("User with phone '" + request.getPhone() + "' already exists");
        }
        User user = User.builder()
                .phone(normalizePhone(request.getPhone()))
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .email(request.getEmail())
                .role("CUSTOMER")
                .enabled(true)
                .build();
        user = userRepository.save(user);
        return createTokens(user, truncate(userAgent, 255), ipAddress, userAgent);
    }

    public AuthResponse login(AuthRequest request, String ipAddress, String userAgent) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizePhone(request.getPhone()), request.getPassword())
        );
        User user = (User) auth.getPrincipal();
        return createTokens(user, truncate(userAgent, 255), ipAddress, userAgent);
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue, String ipAddress, String userAgent) {
        RefreshToken token = refreshTokenRepository
                .findByTokenAndRevokedFalseAndExpiresAtAfter(refreshTokenValue, Instant.now())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired refresh token"));

        token.setRevoked(true);
        refreshTokenRepository.save(token);

        User user = token.getUser();
        return createTokens(user, truncate(userAgent, 255), ipAddress, userAgent);
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByTokenAndRevokedFalseAndExpiresAtAfter(refreshTokenValue, Instant.now())
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    public List<SessionDto> getSessions(Long userId, String currentToken) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        return refreshTokenRepository.findByUserAndRevokedFalseAndExpiresAtAfter(user, Instant.now())
                .stream()
                .map(t -> SessionDto.builder()
                        .id(t.getId())
                        .deviceInfo(t.getDeviceInfo())
                        .ipAddress(t.getIpAddress())
                        .userAgent(t.getUserAgent())
                        .createdAt(t.getCreatedAt())
                        .expiresAt(t.getExpiresAt())
                        .current(t.getToken().equals(currentToken))
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public void revokeSession(Long userId, Long sessionId) {
        RefreshToken token = refreshTokenRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));
        if (!token.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Session does not belong to user");
        }
        token.setRevoked(true);
        refreshTokenRepository.save(token);
    }

    @Transactional
    public void revokeAllSessions(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        refreshTokenRepository.findByUserAndRevokedFalseAndExpiresAtAfter(user, Instant.now())
                .forEach(t -> {
                    t.setRevoked(true);
                    refreshTokenRepository.save(t);
                });
    }

    public UserDto getUserById(Long id) {
        return toDto(userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id)));
    }

    private AuthResponse createTokens(User user, String deviceInfo, String ipAddress, String userAgent) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getPhone(), user.getRole());
        long expiresAt = Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()).toEpochMilli();

        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString().replace("-", ""))
                .user(user)
                .deviceInfo(deviceInfo)
                .ipAddress(ipAddress)
                .userAgent(userAgent != null ? truncate(userAgent, 500) : null)
                .expiresAt(Instant.ofEpochMilli(expiresAt))
                .createdAt(Instant.now())
                .revoked(false)
                .build();
        refreshToken = refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(900)  // 15 min in seconds
                .user(toDto(user))
                .build();
    }

    private static String normalizePhone(String phone) {
        if (phone == null) return null;
        return phone.replaceAll("[^0-9+]", "");
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }

    private static UserDto toDto(User u) {
        return UserDto.builder()
                .id(u.getId())
                .phone(u.getPhone())
                .name(u.getName())
                .email(u.getEmail())
                .role(u.getRole())
                .build();
    }
}
