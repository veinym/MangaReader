package com.zhaiyk.mangareader.mangadexapi;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class WebClientConfig {
    @Bean
    public RestClient mangaDexRestClient() {
        return RestClient.builder()
                .baseUrl("https://api.mangadex.org")
                .defaultHeader("User-Agent", "MangaReaderApp/1.0 (your-email@example.com)") // MangaDex просит указывать User-Agent
                .build();
    }
}
