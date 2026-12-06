package com.zhaiyk.mangareader.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class MangaDexServiceTest {
    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://api.mangadex.org");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final MangaDexService service = new MangaDexService(builder.build(), new ObjectMapper());

    @Test
    void upstreamFailureIsNotReportedAsAnEmptyCatalog() {
        server.expect(anything()).andRespond(withServerError());
        var error = assertThrows(ResponseStatusException.class, () -> service.getAllManga(10, 0));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void emptyChapterFeedIsAValidEmptyResult() {
        server.expect(anything()).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));
        assertTrue(service.getMangaChapters("manga-id", "ru").isEmpty());
        server.verify();
    }

    @Test
    void pagesUseTheRequestedQuality() {
        server.expect(anything()).andRespond(withSuccess("""
                {"baseUrl":"https://images.example", "chapter":{"hash":"abc", "data":["full.jpg"], "dataSaver":["small.jpg"]}}
                """, MediaType.APPLICATION_JSON));
        assertEquals("https://images.example/data-saver/abc/small.jpg", service.getChapterPages("chapter-id", true).getFirst());
        server.verify();
    }

    @Test
    void sortsNumbersAndKeepsUnnumberedAndDistinctVolumes() {
        server.expect(anything()).andRespond(withSuccess("""
                {"total":10,"data":[
                  {"id":"10","attributes":{"chapter":"10","title":"Ten"}},
                  {"id":"2","attributes":{"chapter":"2"}},
                  {"id":"decimal","attributes":{"chapter":"2.5"}},
                  {"id":"one","attributes":{"chapter":"1","volume":"1","pages":20,"publishAt":"2023-01-01T00:00:00Z"}},
                  {"id":"one-external","attributes":{"chapter":"1.0","volume":"1","pages":0,"externalUrl":"https://example.com","publishAt":"2025-01-01T00:00:00Z"}},
                  {"id":"one-new","attributes":{"chapter":"1.00","volume":"1","pages":20,"publishAt":"2024-01-01T00:00:00Z"}},
                  {"id":"one-vol2","attributes":{"chapter":"1","volume":"2"}},
                  {"id":"special-a","attributes":{"chapter":null,"title":"Special A"}},
                  {"id":"special-b","attributes":{"chapter":null,"title":"Special B"}},
                  {"id":"extra","attributes":{"chapter":"extra"}}
                ]}
                """, MediaType.APPLICATION_JSON));

        var chapters = service.getMangaChapters("manga-id", "ru");
        assertEquals(8, chapters.size());
        assertEquals(java.util.List.of("one-new", "one-vol2", "2", "decimal", "10"),
                chapters.subList(0, 5).stream().map(c -> c.id()).toList());
        assertEquals(0, chapters.get(3).chapterNumber().compareTo(new BigDecimal("2.5")));
        assertEquals("1.00", chapters.getFirst().chapter());
        assertTrue(chapters.stream().anyMatch(c -> c.id().equals("special-a") && c.chapterNumber() == null));
        assertTrue(chapters.stream().anyMatch(c -> c.id().equals("special-b") && c.chapterNumber() == null));
        assertTrue(chapters.stream().anyMatch(c -> c.id().equals("extra") && c.chapterNumber() == null));
        server.verify();
    }

    @Test
    void fetchesAllFeedPagesWithCorrectLanguageAndOffset() throws Exception {
        var mapper = new ObjectMapper();
        var first = mapper.createObjectNode();
        first.put("total", 502);
        var data = first.putArray("data");
        IntStream.rangeClosed(1, 500).forEach(i -> {
            var chapter = data.addObject();
            chapter.put("id", "id-" + i);
            chapter.putObject("attributes").put("chapter", Integer.toString(i));
        });
        server.expect(request -> {
                    String query = java.net.URLDecoder.decode(request.getURI().getRawQuery(), java.nio.charset.StandardCharsets.UTF_8);
                    assertTrue(query.contains("translatedLanguage[]=ru"), query);
                    assertTrue(query.contains("order[chapter]=asc"), query);
                })
                .andExpect(queryParam("limit", "500"))
                .andExpect(queryParam("offset", "0"))
                .andRespond(withSuccess(mapper.writeValueAsString(first), MediaType.APPLICATION_JSON));
        server.expect(queryParam("offset", "500"))
                .andRespond(withSuccess("""
                        {"total":502,"data":[
                          {"id":"id-501","attributes":{"chapter":"501"}},
                          {"id":"id-502","attributes":{"chapter":"502"}}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        var chapters = service.getMangaChapters("manga-id", "ru");
        assertEquals(502, chapters.size());
        assertEquals("id-502", chapters.getLast().id());
        server.verify();
    }

    @Test
    void rejectsFeedBeyondMangaDexResultLimitInsteadOfSilentlyTruncating() {
        server.expect(anything()).andRespond(withSuccess("{\"total\":10001,\"data\":[]}", MediaType.APPLICATION_JSON));
        var error = assertThrows(ResponseStatusException.class, () -> service.getMangaChapters("manga-id", "en"));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatusCode());
        server.verify();
    }
}
