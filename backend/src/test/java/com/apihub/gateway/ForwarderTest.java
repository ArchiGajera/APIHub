package com.apihub.gateway;

import static org.junit.jupiter.api.Assertions.*;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.*;
import java.util.Map;
import org.junit.jupiter.api.*;

class ForwarderTest {
    private HttpServer server;
    private final InetAddress local = InetAddress.getLoopbackAddress();

    @BeforeEach void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(local, 0), 0);
        server.createContext("/", x -> {
            var path = x.getRequestURI().getPath();
            if (path.equals("/slow")) try { Thread.sleep(800); } catch (InterruptedException ignored) {}
            if (path.equals("/moved")) x.getResponseHeaders().set("Location", "http://169.254.169.254/");
            var reply = path.equals("/big") ? new byte[2_100_000]
                : (x.getRequestMethod() + " " + x.getRequestURI() + " " + new String(x.getRequestBody().readAllBytes())).getBytes();
            x.sendResponseHeaders(path.equals("/moved") ? 302 : 200, reply.length);
            try (var out = x.getResponseBody()) { out.write(reply); }
        });
        server.start();
    }
    @AfterEach void stop() { server.stop(0); }

    private Forwarder.Response send(String method, String path, String body) throws IOException {
        var target = URI.create("http://upstream.test:" + server.getAddress().getPort() + path);
        return new Forwarder(300).send(local, target, method, Map.of(), body.getBytes());
    }
    @Test void sendsMethodQueryAndBodyToPinnedAddress() throws IOException {
        assertEquals("POST /a?x=1 hi", new String(send("POST", "/a?x=1", "hi").body()));
    }
    @Test void doesNotFollowRedirects() throws IOException { assertEquals(302, send("GET", "/moved", "").status()); }
    @Test void timesOut() { assertThrows(SocketTimeoutException.class, () -> send("GET", "/slow", "")); }
    @Test void limitsResponseSize() { assertThrows(IOException.class, () -> send("GET", "/big", "")); }
    @Test void refusesHeaderInjection() {
        assertThrows(IllegalArgumentException.class, () -> new Forwarder(300).send(local,
            URI.create("http://upstream.test:" + server.getAddress().getPort() + "/"), "GET", Map.of("A", "b\r\nC: d"), new byte[0]));
    }
    @Test void endpointMatching() {
        assertTrue(EndpointPath.matches("/users/{id}", "/users/7"));
        for (var bad : new String[] {"/users/", "/users/..", "/users/%2e%2e", "/users/7/x", "/admin/7"})
            assertFalse(EndpointPath.matches("/users/{id}", bad), bad);
    }
}
