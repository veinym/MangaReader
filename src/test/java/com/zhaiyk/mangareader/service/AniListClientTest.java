package com.zhaiyk.mangareader.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class AniListClientTest {
    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://graphql.anilist.co");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final AniListClient client = new AniListClient(builder.build(), new ObjectMapper(), true);

    @Test
    void readsOnlyExplicitMatchingId() {
        server.expect(method(org.springframework.http.HttpMethod.POST)).andRespond(withSuccess(
                "{\"data\":{\"Media\":{\"id\":42,\"chapters\":108,\"status\":\"FINISHED\"}}}", MediaType.APPLICATION_JSON));
        var metadata = client.findById("42").orElseThrow();
        assertEquals(108, metadata.chapters());
        assertEquals("FINISHED", metadata.status());
        server.verify();
    }

    @Test
    void failureAndUnknownIdRemainOptional() {
        server.expect(anything()).andRespond(withServerError());
        assertTrue(client.findById("42").isEmpty());
        assertTrue(client.findById("not-an-id").isEmpty());
        server.verify();
    }
}
