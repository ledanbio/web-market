package com.webshop.auth.repository;

import com.webshop.auth.entity.RefreshToken;
import com.webshop.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenAndRevokedFalseAndExpiresAtAfter(String token, Instant now);
    List<RefreshToken> findByUserAndRevokedFalseAndExpiresAtAfter(User user, Instant now);
    void deleteByUserAndRevokedTrue(User user);
}
