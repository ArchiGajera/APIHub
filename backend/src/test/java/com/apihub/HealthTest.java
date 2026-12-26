package com.apihub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/** Needs running PostgreSQL and Redis; skipped when POSTGRES_PASSWORD is unset. */
@EnabledIfEnvironmentVariable(named = "POSTGRES_PASSWORD", matches = ".+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthTest {
    @Value("${local.server.port}") int port;

    private int status(String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void healthIsPublicAndUp() throws Exception { assertEquals(200, status("/api/v1/health")); }

    @Test
    void otherPathsAreDenied() throws Exception { assertEquals(401, status("/api/v1/anything")); }
}
