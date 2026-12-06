package com.zhaiyk.mangareader.dto;

import java.math.BigDecimal;

public record ChapterResponseDTO(
        String id,
        BigDecimal chapterNumber,
        String chapter,
        String volume,
        String title
) {}
