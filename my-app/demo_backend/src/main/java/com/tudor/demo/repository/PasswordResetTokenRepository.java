package com.tudor.demo.repository;

import com.tudor.demo.model.User;
import java.util.Optional;
import com.tudor.demo.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    PasswordResetToken findByToken(String token);
    Optional<PasswordResetToken> findByUser(User user);
}
