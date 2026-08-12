package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MangaDexResponseDTO(
        String result,
        MangaData data
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MangaData(
            String id,
            String type,
            MangaAttributes attributes,
            List<Relationship> relationships // 1. Добавили связи
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MangaAttributes(
            Map<String, String> title,
            Map<String, String> description,
            String coverUrl // 2. Сюда бэк запишет готовую ссылку для Android
    ) {
        // Метод для создания копии рекорда с заполненным URL обложки
        public MangaAttributes withCoverUrl(String coverUrl) {
            return new MangaAttributes(this.title, this.description, coverUrl);
        }
    }

    // 3. Модели для парсинга связей MangaDex
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Relationship(
            String id,
            String type,
            RelationshipAttributes attributes
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RelationshipAttributes(
            String fileName
    ) {}
}