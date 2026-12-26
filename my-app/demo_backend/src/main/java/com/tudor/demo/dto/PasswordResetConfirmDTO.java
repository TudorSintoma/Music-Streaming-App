package com.tudor.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.ToString;

@Data
public class PasswordResetConfirmDTO {
    @NotBlank(message = "Token is required")
    @ToString.Exclude
    private String token;

    @NotBlank(message = "Password is required")
    @Pattern(regexp = UserCreateDTO.PASSWORD_REGEX, message = UserCreateDTO.PASSWORD_MESSAGE)
    @ToString.Exclude
    private String newPassword;
}
