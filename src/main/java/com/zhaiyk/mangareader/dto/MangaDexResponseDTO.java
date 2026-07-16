package com.zhaiyk.mangareader.dto;

import java.util.Map;

public record MangaDexResponseDTO(
        String result,
        MangaData data
) {
    public record  MangaData(
            String id,
            String type,
            MangaAttributes attributes
    ){

    }
    public record MangaAttributes(
            Map<String, String> title,
            Map<String, String> description
    ){

    }
}
