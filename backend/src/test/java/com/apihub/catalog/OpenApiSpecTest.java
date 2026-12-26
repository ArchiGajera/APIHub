package com.apihub.catalog;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class OpenApiSpecTest {
    private static final String HEAD = "openapi: 3.0.3\ninfo: {title: Weather}\n";

    private void rejected(String text) { assertThrows(IllegalArgumentException.class, () -> OpenApiSpec.operations(text), text); }

    @Test void readsYamlAndJson() {
        var yaml = OpenApiSpec.operations(HEAD + "paths:\n  /weather/current:\n    get: {summary: Now}\n    head: {}\n");
        assertEquals(1, yaml.size());
        assertEquals("GET", yaml.get(0).method());
        assertEquals("Now", yaml.get(0).description());
        assertEquals(1, OpenApiSpec.operations("{\"openapi\":\"3.1.0\",\"info\":{\"title\":\"t\"},\"paths\":{\"/a\":{\"post\":{}}}}").size());
    }
    @Test void rejectsBadDocuments() {
        rejected("");
        rejected("{not json");
        rejected("swagger: '2.0'\npaths: {}");
        rejected(HEAD);
        rejected(HEAD + "paths: {}");
        rejected(HEAD + "paths:\n  /../admin:\n    get: {}");
        rejected(HEAD + "paths:\n  'http://evil.example/x':\n    get: {}");
        rejected("x".repeat(500_001));
    }
}
