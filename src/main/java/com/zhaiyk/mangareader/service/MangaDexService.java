package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.AtHomeResponseDTO;
import com.zhaiyk.mangareader.dto.ChapterResponseDTO;
import com.zhaiyk.mangareader.dto.MangaDexChapterData;
import com.zhaiyk.mangareader.dto.MangaDexResponseDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MangaDexService {
    private final RestClient mangaDexRestClient;
    private final ObjectMapper objectMapper;

    // Вспомогательный метод для сборки URL обложки
    private String extractCoverUrl(MangaDexResponseDTO.MangaData mangaData) {
        if (mangaData.relationships() == null) {
            return null;
        }
        return mangaData.relationships().stream()
                .filter(rel -> "cover_art".equals(rel.type()))
                .filter(rel -> rel.attributes() != null && rel.attributes().fileName() != null)
                .findFirst()
                .map(rel -> {
                    String mangaId = mangaData.id();
                    String fileName = rel.attributes().fileName();
                    // Для превью в сетке используем оптимизированный размер .256.jpg
                    // (если нужен оригинал — просто удали ".256.jpg" в конце)
                    return "https://uploads.mangadex.org/covers/" + mangaId + "/" + fileName + ".256.jpg";
                })
                .orElse(null);
    }

    // Для одной манги: добавляем параметр includes и собираем обложку
    public MangaDexResponseDTO getMangaById(String id) {
        log.debug("getMangaById: {}", id);
        MangaDexResponseDTO response = mangaDexRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/manga/{id}")
                        .queryParam("includes[]", "cover_art") // запрашиваем обложку у MangaDex
                        .build(id))
                .retrieve()
                .body(MangaDexResponseDTO.class);

        if (response != null && response.data() != null) {
            MangaDexResponseDTO.MangaData mangaData = response.data();
            String coverUrl = extractCoverUrl(mangaData);

            MangaDexResponseDTO.MangaAttributes updatedAttributes =
                    mangaData.attributes().withCoverUrl(coverUrl);

            MangaDexResponseDTO.MangaData updatedData = new MangaDexResponseDTO.MangaData(
                    mangaData.id(),
                    mangaData.type(),
                    updatedAttributes,
                    mangaData.relationships()
            );
            return new MangaDexResponseDTO(response.result(), updatedData);
        }
        return response;
    }

    // Для списка манг: парсим дерево и для каждого элемента генерируем обложку
    public List<MangaDexResponseDTO> getAllManga(int limit, int offset) {
        try {
            String rawJson = mangaDexRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/manga")
                            .queryParam("limit", limit)
                            .queryParam("offset", offset)
                            .queryParam("includes[]", "cover_art")
                            .queryParam("order[followedCount]", "desc")
                            .build())
                    .retrieve()
                    .body(String.class);

            if (rawJson == null) return List.of();

            JsonNode rootNode = objectMapper.readTree(rawJson);
            JsonNode dataNode = rootNode.get("data");

            if (dataNode == null || !dataNode.isArray()) {
                return List.of();
            }

            // 1. Десериализуем элементы сырого массива
            List<MangaDexResponseDTO.MangaData> mangaDataList = objectMapper.convertValue(
                    dataNode,
                    new TypeReference<List<MangaDexResponseDTO.MangaData>>() {}
            );

            // 2. Обогащаем каждый элемент ссылкой на обложку и оборачиваем в DTO
            return mangaDataList.stream()
                    .map(mangaData -> {
                        String coverUrl = extractCoverUrl(mangaData);
                        MangaDexResponseDTO.MangaAttributes updatedAttributes =
                                mangaData.attributes().withCoverUrl(coverUrl);

                        MangaDexResponseDTO.MangaData updatedData = new MangaDexResponseDTO.MangaData(
                                mangaData.id(),
                                mangaData.type(),
                                updatedAttributes,
                                mangaData.relationships()
                        );
                        return new MangaDexResponseDTO("ok", updatedData);
                    })
                    .toList();

        } catch (Exception e) {
            log.error("Ошибка при получении страницы манг (offset={})", offset, e);
            return List.of();
        }
    }

    public List<ChapterResponseDTO> getMangaChapters(String mangaId, String lang) {
        try {
            List<MangaDexChapterData> allRawChapters = new java.util.ArrayList<>();
            int limit = 500;
            int offset = 0;
            boolean hasMore = true;

            // Выкачиваем ВСЕ главы манги циклами по 500 штук
            while (hasMore) {
                final int currentOffset = offset;
                String rawJson = mangaDexRestClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/manga/{id}/feed")
                                .queryParam("translatedLanguage[]", lang)
                                .queryParam("order[chapter]", "asc")
                                .queryParam("limit", limit)
                                .queryParam("offset", currentOffset)
                                .queryParam("includeFutureUpdates", "0")
                                .build(mangaId))
                        .retrieve()
                        .body(String.class);

                if (rawJson == null) break;

                JsonNode root = objectMapper.readTree(rawJson);
                JsonNode dataNode = root.get("data");

                if (dataNode == null || !dataNode.isArray() || dataNode.isEmpty()) {
                    hasMore = false;
                } else {
                    List<MangaDexChapterData> pageChapters = objectMapper.convertValue(
                            dataNode,
                            new TypeReference<List<MangaDexChapterData>>() {}
                    );
                    allRawChapters.addAll(pageChapters);

                    // Если вернулось меньше 500, значит дошли до конца
                    if (pageChapters.size() < limit) {
                        hasMore = false;
                    } else {
                        offset += limit;
                    }
                }
            }

            // Фильтруем, убираем дубликаты и сортируем
            java.util.Set<String> seenChapters = new java.util.HashSet<>();

            return allRawChapters.stream()
                    .filter(ch -> ch.attributes() != null && ch.attributes().chapter() != null)
                    // Численная сортировка (чтобы 2 была перед 10, а не после)
                    .sorted((c1, c2) -> {
                        try {
                            double num1 = Double.parseDouble(c1.attributes().chapter());
                            double num2 = Double.parseDouble(c2.attributes().chapter());
                            return Double.compare(num1, num2);
                        } catch (NumberFormatException e) {
                            return 0;
                        }
                    })
                    // Оставляем только первый вариант перевода для каждого номера главы
                    .filter(ch -> seenChapters.add(ch.attributes().chapter()))
                    .map(ch -> new ChapterResponseDTO(
                            ch.id(),
                            ch.attributes().chapter(),
                            ch.attributes().title() != null ? ch.attributes().title() : ""
                    ))
                    .toList();

        } catch (Exception e) {
            log.error("Ошибка при получении всех глав для манги {}", mangaId, e);
            return List.of();
        }
    }

    public List<String> getChapterPages(String chapterId, boolean dataSaver) {
        try {
            log.info("Requesting At-Home server for chapter: {}", chapterId);

            AtHomeResponseDTO response = mangaDexRestClient.get()
                    .uri("/at-home/server/{chapterId}", chapterId)
                    .header("User-Agent", "MangaReaderApp/1.0") // Обязательный User-Agent для MangaDex
                    .retrieve()
                    .body(AtHomeResponseDTO.class);

            if (response == null || response.chapter() == null) {
                log.warn("Response or chapter object is null for chapterId: {}", chapterId);
                return List.of();
            }

            String baseUrl = response.baseUrl();
            String hash = response.chapter().hash();
            List<String> pageFiles = dataSaver ? response.chapter().dataSaver() : response.chapter().data();

            if (pageFiles == null || pageFiles.isEmpty()) {
                log.warn("Page files list is empty for chapterId: {}", chapterId);
                return List.of();
            }

            String qualityPath = dataSaver ? "/data-saver/" : "/data/";

            List<String> fullUrls = pageFiles.stream()
                    .map(fileName -> baseUrl + qualityPath + hash + "/" + fileName)
                    .toList();

            log.info("Successfully assembled {} page URLs", fullUrls.size());
            return fullUrls;

        } catch (Exception e) {
            log.error("Error fetching pages for chapter {}", chapterId, e);
            return List.of();
        }
    }
}