package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MangaDexChapterData(
        String id,
        ChapterAttributes attributes
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChapterAttributes(
            String chapter,
            String title,
            String volume,
            Integer pages,
            String externalUrl,
            String publishAt
    ) {}
}
