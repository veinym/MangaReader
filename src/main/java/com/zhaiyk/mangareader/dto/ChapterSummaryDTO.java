package com.zhaiyk.mangareader.dto;

import java.util.List;

public record ChapterSummaryDTO(
        List<ChapterResponseDTO> chapters,
        Integer expectedChapters,
        int availableChapters,
        Boolean incomplete,
        String publicationStatus,
        String officialUrl
) {}
