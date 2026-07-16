package com.zhaiyk.mangareader.controller;

import com.zhaiyk.mangareader.dto.MangaDexResponseDTO;
import com.zhaiyk.mangareader.service.MangaDexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manga")
@RequiredArgsConstructor
@Slf4j
public class MangaDexController {
    private final MangaDexService mangaDexService;

    @GetMapping("/{id}")
    public ResponseEntity<MangaDexResponseDTO> getMangaDetails(@PathVariable String id) {
        MangaDexResponseDTO responseDTO = mangaDexService.getMangaById(id);
        return ResponseEntity.ok(responseDTO);
    }
}
