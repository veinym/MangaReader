package com.zhaiyk.mangareader.mangadexapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class WebClientConfig {
    @Bean
    @Primary
    public RestClient mangaDexRestClient() {
        return RestClient.builder()
                .baseUrl("https://api.mangadex.org")
                .defaultHeader("User-Agent", "MangaReaderApp/1.0 (your-email@example.com)") // MangaDex просит указывать User-Agent
                .build();
    }

    @Bean
    public RestClient aniListRestClient() {
        var httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(java.time.Duration.ofSeconds(4));
        return RestClient.builder().baseUrl("https://graphql.anilist.co")
                .requestFactory(factory).build();
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
