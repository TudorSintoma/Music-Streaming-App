package com.tudor.demo.service;

import com.tudor.demo.model.PasswordResetToken;
import com.tudor.demo.model.User;
import com.tudor.demo.repository.PasswordResetTokenRepository;
import com.tudor.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PasswordResetService {

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;


    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void requestReset(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            // One token per user: a new request replaces the previous link
            PasswordResetToken token = passwordResetTokenRepository.findByUser(user)
                    .orElseGet(PasswordResetToken::new);
            token.setUser(user);
            token.setToken(UUID.randomUUID().toString());
            token.setExpiryDate(LocalDateTime.now().plusMinutes(30));
            passwordResetTokenRepository.save(token);

            emailService.sendPasswordResetEmail(user.getEmail(),
                    frontendUrl + "/reset-password?token=" + token.getToken());
        });
    }

    public boolean resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token);
        if (resetToken != null && resetToken.getExpiryDate().isAfter(LocalDateTime.now())) {
            User user = resetToken.getUser();
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);
            passwordResetTokenRepository.delete(resetToken);
            return true;
        }
        return false;
    }
}
