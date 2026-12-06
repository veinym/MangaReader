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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;

@Service
@RequiredArgsConstructor
@Slf4j
public class MangaDexSource implements MangaSource {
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
        return getMangaList(null, limit, offset);
    }

    public List<MangaDexResponseDTO> searchManga(String title, int limit, int offset) {
        return getMangaList(title, limit, offset);
    }

    private List<MangaDexResponseDTO> getMangaList(String title, int limit, int offset) {
        try {
            String rawJson = mangaDexRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/manga")
                            .queryParam("limit", limit)
                            .queryParam("offset", offset)
                            .queryParamIfPresent("title", java.util.Optional.ofNullable(title))
                            .queryParam("includes[]", "cover_art")
                            .queryParam("order[followedCount]", "desc")
                            .build())
                    .retrieve()
                    .body(String.class);

            if (rawJson == null) throw new IllegalStateException("Empty MangaDex response");

            JsonNode rootNode = objectMapper.readTree(rawJson);
            JsonNode dataNode = rootNode.get("data");

            if (dataNode == null || !dataNode.isArray()) {
                throw new IllegalStateException("Invalid MangaDex manga list");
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
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MangaDex catalog is unavailable", e);
        }
    }

    public SourceLinks getSourceLinks(String mangaId) {
        String rawJson = mangaDexRestClient.get().uri("/manga/{id}", mangaId)
                .retrieve().body(String.class);
        try {
            if (rawJson == null) return new SourceLinks(null, null);
            JsonNode links = objectMapper.readTree(rawJson).path("data").path("attributes").path("links");
            return new SourceLinks(links.path("al").asText(null), links.path("engtl").asText(null));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Invalid MangaDex metadata", e);
        }
    }

    public List<ChapterResponseDTO> getMangaChapters(String mangaId, String lang) {
        try {
            List<MangaDexChapterData> allRawChapters = new ArrayList<>();
            int offset = 0;
            // MangaDex limits any single result set to 10,000 entries.
            while (true) {
                final int currentOffset = offset;
                final int limit = Math.min(500, 10000 - offset);
                String rawJson = mangaDexRestClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/manga/{id}/feed")
                                .queryParam("translatedLanguage[]", lang)
                                .queryParam("order[chapter]", "asc")
                            .queryParam("order[publishAt]", "asc")
                                .queryParam("limit", limit)
                                .queryParam("offset", currentOffset)
                                .queryParam("includeFutureUpdates", "0")
                                .build(mangaId))
                        .retrieve()
                        .body(String.class);

                if (rawJson == null) throw new IllegalStateException("Empty MangaDex response");

                JsonNode root = objectMapper.readTree(rawJson);
                JsonNode dataNode = root.get("data");

                if (dataNode == null || !dataNode.isArray()) {
                    throw new IllegalStateException("Invalid MangaDex chapter feed");
                }
                JsonNode totalNode = root.get("total");
                Integer total = totalNode != null && totalNode.canConvertToInt() ? totalNode.intValue() : null;
                if (total != null && total > 10000) {
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "MangaDex feed exceeds its 10,000-result pagination limit");
                }
                if (dataNode.isEmpty()) {
                    if (total != null && offset < total) throw new IllegalStateException("Incomplete MangaDex chapter feed");
                    break;
                }
                List<MangaDexChapterData> pageChapters = objectMapper.convertValue(
                        dataNode, new TypeReference<List<MangaDexChapterData>>() {});
                allRawChapters.addAll(pageChapters);
                offset += pageChapters.size();
                if ((total != null && offset >= total) || (total == null && pageChapters.size() < limit)) break;
                if (offset >= 10000) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "MangaDex feed reached its pagination limit");
            }

            // Keep distinct unnumbered/non-numeric chapters. Numeric duplicates are
            // grouped by number AND volume to preserve series with numbering resets.
            Map<String, MangaDexChapterData> unique = new LinkedHashMap<>();
            for (MangaDexChapterData ch : allRawChapters) {
                if (ch == null || ch.id() == null || ch.id().isBlank()) {
                    throw new IllegalStateException("MangaDex returned a chapter without an id");
                }
                var attributes = ch.attributes();
                BigDecimal number = parseChapterNumber(attributes == null ? null : attributes.chapter());
                String volume = attributes == null ? null : attributes.volume();
                String key = number == null ? "id:" + ch.id()
                        : "number:" + number.stripTrailingZeros().toPlainString() + ":volume:" + (volume == null ? "" : volume.trim());
                unique.merge(key, ch, MangaDexSource::preferredChapter);
            }
            return unique.values().stream()
                    .map(ch -> {
                        var a = ch.attributes();
                        return new ChapterResponseDTO(ch.id(), parseChapterNumber(a == null ? null : a.chapter()),
                                a == null ? null : a.chapter(), a == null ? null : a.volume(), a == null ? null : a.title());
                    })
                    .sorted(Comparator.comparing(ChapterResponseDTO::chapterNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(ChapterResponseDTO::volume, Comparator.nullsLast(String::compareTo))
                            .thenComparing(ChapterResponseDTO::chapter, Comparator.nullsLast(String::compareTo))
                            .thenComparing(ChapterResponseDTO::id))
                    .toList();

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Ошибка при получении всех глав для манги {}", mangaId, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MangaDex chapter feed is unavailable", e);
        }
    }

    private static BigDecimal parseChapterNumber(String chapter) {
        if (chapter == null || chapter.isBlank()) return null;
        try {
            return new BigDecimal(chapter.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static MangaDexChapterData preferredChapter(MangaDexChapterData first, MangaDexChapterData second) {
        Comparator<MangaDexChapterData> preference = Comparator
                .comparingInt(MangaDexSource::isReadableOnMangaDex)
                .thenComparing(MangaDexSource::publishedAt)
                .thenComparing(MangaDexChapterData::id);
        return preference.compare(first, second) >= 0 ? first : second;
    }

    private static int isReadableOnMangaDex(MangaDexChapterData chapter) {
        var a = chapter.attributes();
        return a != null && a.pages() != null && a.pages() > 0 && (a.externalUrl() == null || a.externalUrl().isBlank()) ? 1 : 0;
    }

    private static Instant publishedAt(MangaDexChapterData chapter) {
        var a = chapter.attributes();
        if (a == null || a.publishAt() == null) return Instant.MIN;
        try {
            return Instant.parse(a.publishAt());
        } catch (DateTimeParseException e) {
            return Instant.MIN;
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
                throw new IllegalStateException("Invalid MangaDex at-home response");
            }

            String baseUrl = response.baseUrl();
            String hash = response.chapter().hash();
            if (baseUrl == null || baseUrl.isBlank() || hash == null || hash.isBlank()) {
                throw new IllegalStateException("Invalid MangaDex at-home server or chapter hash");
            }
            List<String> pageFiles = dataSaver ? response.chapter().dataSaver() : response.chapter().data();

            if (pageFiles == null) {
                throw new IllegalStateException("Missing MangaDex page list");
            }
            if (pageFiles.isEmpty()) {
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
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MangaDex pages are unavailable", e);
        }
    }
}
