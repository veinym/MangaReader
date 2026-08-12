package com.zhaiyk.mangareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ChapterResponseDTO(
        String id,
        String chapter,
        String title
) {
    // Этот конструктор научит Jackson доставать chapter и title из attributes
    @JsonProperty("attributes")
    private void unpackAttributes(java.util.Map<String, Object> attributes) {
        if (attributes != null) {
            // Переменные record финальные, поэтому создаем маппинг в Service или через промежуточный DTO
        }
    }
}