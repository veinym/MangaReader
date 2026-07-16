package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.MangaDexResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class MangaDexService {
    private final RestClient mangaDexRestClient;

    public MangaDexResponseDTO getMangaById(String id){
        return mangaDexRestClient.get()
                .uri("/manga/{id}", id)
                .retrieve()
                .body(MangaDexResponseDTO.class);
    }
}
