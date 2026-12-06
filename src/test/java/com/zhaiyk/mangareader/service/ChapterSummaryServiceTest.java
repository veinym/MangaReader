package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.ChapterResponseDTO;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChapterSummaryServiceTest {
    private final MangaSource source = mock(MangaSource.class);
    private final AniListClient aniList = mock(AniListClient.class);
    private final ChapterSummaryService service = new ChapterSummaryService(source, aniList);

    @Test
    void detectsIncompleteWithoutCountingPartsAsWholeChapters() {
        var chapters = List.of(chapter("a", "1.1"), chapter("b", "1.2"), chapter("c", "2"), chapter("extra", null));
        when(source.getMangaChapters("manga", "ru")).thenReturn(chapters);
        when(source.getSourceLinks("manga")).thenReturn(new MangaSource.SourceLinks("42", "https://www.viz.com/series"));
        when(aniList.findById("42")).thenReturn(Optional.of(new AniListClient.Metadata(100, "FINISHED")));

        var result = service.getSummary("manga", "ru");
        assertEquals(chapters, result.chapters());
        assertEquals(2, result.availableChapters());
        assertEquals(100, result.expectedChapters());
        assertEquals(Boolean.TRUE, result.incomplete());
        assertEquals("https://www.viz.com/series", result.officialUrl());
    }

    @Test
    void handlesCompleteUnknownAndUntrustedLinks() {
        var chapters = java.util.stream.IntStream.rangeClosed(1, 80)
                .mapToObj(i -> chapter("id-" + i, Integer.toString(i))).toList();
        when(source.getMangaChapters("manga", "en")).thenReturn(chapters);
        when(source.getSourceLinks("manga")).thenReturn(new MangaSource.SourceLinks("42", "https://viz.com.evil.example/"));
        when(aniList.findById("42")).thenReturn(Optional.of(new AniListClient.Metadata(100, "FINISHED")));
        var result = service.getSummary("manga", "en");
        assertEquals(Boolean.FALSE, result.incomplete());
        assertNull(result.officialUrl());

        when(aniList.findById("42")).thenReturn(Optional.empty());
        result = service.getSummary("manga", "en");
        assertNull(result.expectedChapters());
        assertNull(result.incomplete());
        assertEquals(chapters, result.chapters());
    }

    @Test
    void returnsChaptersWhenSourceMetadataFails() {
        var chapters = List.of(chapter("one", "1"));
        when(source.getMangaChapters("manga", "ru")).thenReturn(chapters);
        when(source.getSourceLinks("manga")).thenThrow(new IllegalStateException("unavailable"));
        var result = service.getSummary("manga", "ru");
        assertEquals(chapters, result.chapters());
        assertNull(result.incomplete());
        assertNull(result.officialUrl());
    }

    private static ChapterResponseDTO chapter(String id, String number) {
        return new ChapterResponseDTO(id, number == null ? null : new BigDecimal(number), number, null, null);
    }
}
