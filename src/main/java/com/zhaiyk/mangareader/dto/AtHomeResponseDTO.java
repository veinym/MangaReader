package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AtHomeResponseDTO(
        String result,
        String baseUrl,
        ChapterPages chapter
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChapterPages(
            String hash,
            List<String> data,
            List<String> dataSaver
    ) {}
}