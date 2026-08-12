package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ChapterFeedResponseDTO(
        String result,
        List<ChapterData> data,
        int total,
        int limit,
        int offset
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChapterData(
            String id,
            String type,
            ChapterAttributes attributes
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChapterAttributes(
            String volume,
            String chapter,
            String title,
            String translatedLanguage,
            String pages
    ) {}
}