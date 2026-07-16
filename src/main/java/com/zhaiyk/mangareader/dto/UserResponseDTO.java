package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;

public record UserResponseDTO(
        Long id,
        String username,
        String email,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate dob,

        String phoneNumber,
        String country
) {}
