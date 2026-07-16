package com.zhaiyk.mangareader.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordDTO(
        @NotBlank(message = "Your Current Password is required")
        String currentPassword,
        @NotBlank(message = "New Password is also required, bruh!")
        @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
        String newPassword
) {
}
