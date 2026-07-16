package com.zhaiyk.mangareader.dto;

import jakarta.validation.constraints.NotBlank;

public record ChangeUsernameDTO(
        @NotBlank(message = "New username is required")
        String newUsername
) {
}
