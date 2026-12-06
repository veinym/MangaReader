package com.zhaiyk.mangareader.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.client.RestClient;

/** Compatibility adapter for callers constructing the previous service directly. */
@Deprecated
public class MangaDexService extends MangaDexSource {
    public MangaDexService(RestClient client, ObjectMapper objectMapper) {
        super(client, objectMapper);
    }
}
