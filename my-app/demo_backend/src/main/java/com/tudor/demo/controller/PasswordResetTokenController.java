package com.tudor.demo.controller;

import com.tudor.demo.dto.PasswordResetConfirmDTO;
import com.tudor.demo.service.PasswordResetService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/password-reset")
public class PasswordResetTokenController {

    private final PasswordResetService passwordResetService;

    /** Same answer whether or not the account exists; the token is only ever sent by email. */
    @PostMapping("/request")
    public Map<String, String> requestPasswordReset(@RequestBody Map<String, String> payload) {
        passwordResetService.requestReset(payload.get("email"));
        return Map.of("message", "If an account exists for this email, a reset link has been sent.");
    }

    @PostMapping("/confirm")
    public ResponseEntity<Map<String, Object>> confirmReset(@Valid @RequestBody PasswordResetConfirmDTO dto) {
        if (passwordResetService.resetPassword(dto.getToken(), dto.getNewPassword())) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Password has been reset."));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid or expired token."));
    }
}
