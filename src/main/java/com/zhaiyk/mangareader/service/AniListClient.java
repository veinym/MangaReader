package com.zhaiyk.mangareader.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

@Component
public class AniListClient {
    private static final String QUERY = "query ($id: Int) { Media(id: $id, type: MANGA) { id chapters status } }";
    private final RestClient client;
    private final ObjectMapper mapper;
    private final boolean enabled;

    public AniListClient(@Qualifier("aniListRestClient") RestClient client, ObjectMapper mapper,
                         @Value("${anilist.enabled:true}") boolean enabled) {
        this.client = client;
        this.mapper = mapper;
        this.enabled = enabled;
    }

    public Optional<Metadata> findById(String id) {
        if (!enabled || id == null || !id.matches("[0-9]{1,9}")) return Optional.empty();
        try {
            int numericId = Integer.parseInt(id);
            String response = client.post().contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("query", QUERY, "variables", Map.of("id", numericId)))
                    .retrieve().body(String.class);
            if (response == null) return Optional.empty();
            JsonNode root = mapper.readTree(response);
            if (root.hasNonNull("errors")) return Optional.empty();
            JsonNode media = root.path("data").path("Media");
            if (!media.isObject() || media.path("id").asInt(-1) != numericId) return Optional.empty();
            JsonNode count = media.path("chapters");
            Integer chapters = count.isIntegralNumber() && count.canConvertToInt() && count.intValue() > 0
                    ? count.intValue() : null;
            return Optional.of(new Metadata(chapters, media.path("status").asText(null)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public record Metadata(Integer chapters, String status) {}
}
