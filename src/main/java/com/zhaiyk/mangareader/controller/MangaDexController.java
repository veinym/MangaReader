package com.zhaiyk.mangareader.controller;

import com.zhaiyk.mangareader.dto.ChapterResponseDTO;
import com.zhaiyk.mangareader.dto.MangaDexResponseDTO;
import com.zhaiyk.mangareader.service.MangaDexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manga")
@RequiredArgsConstructor
@Slf4j
public class MangaDexController {
    private final MangaDexService mangaDexService;

    // Эндпоинт для одной манги остается без изменений
    @GetMapping("/{id}")
    public ResponseEntity<MangaDexResponseDTO> getMangaDetails(@PathVariable String id) {
        log.debug("getMangaDetails: {}", id);
        MangaDexResponseDTO responseDTO = mangaDexService.getMangaById(id);
        return ResponseEntity.ok(responseDTO);
    }

    // Возвращаем чистый список моделей MangaData
    @GetMapping("/all/{page}")
    public ResponseEntity<List<MangaDexResponseDTO>> getAllManga(@PathVariable int page) {
        int limit = 10; // Сколько манг на одной странице

        // Формула: Страница 1 -> offset 0 | Страница 2 -> offset 10 | Страница 3 -> offset 20
        int offset = Math.max(0, (page - 1) * limit);

        List<MangaDexResponseDTO> mangaList = mangaDexService.getAllManga(limit, offset);
        return ResponseEntity.ok(mangaList);
    }

    @GetMapping("/{id}/chapters")
    public ResponseEntity<List<ChapterResponseDTO>> getChapters(
            @PathVariable("id") String mangaId,
            @RequestParam(defaultValue = "ru") String lang // Принимаем язык (ru/en)
    ) {
        List<ChapterResponseDTO> chapters = mangaDexService.getMangaChapters(mangaId, lang);
        return ResponseEntity.ok(chapters);
    }

    @GetMapping("/chapters/{chapterId}/pages")
    public ResponseEntity<List<String>> getChapterPages(
            @PathVariable("chapterId") String chapterId, // Явно укажи имя переменной в PathVariable
            @RequestParam(defaultValue = "false") boolean dataSaver
    ) {
        log.info("GET /chapters/{}/pages (dataSaver={})", chapterId, dataSaver);
        List<String> pages = mangaDexService.getChapterPages(chapterId, dataSaver);
        log.info("Found {} pages for chapter {}", pages.size(), chapterId);
        return ResponseEntity.ok(pages);
    }
}
