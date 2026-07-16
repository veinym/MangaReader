package com.zhaiyk.mangareader.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record UserUpdateDTO(

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dob,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number format")
        String phoneNumber,

        @NotBlank(message = "Country is required")
        @Size(min = 2, max = 3, message = "Country code must be 2 or 3 letters")
        String country
) {
}
