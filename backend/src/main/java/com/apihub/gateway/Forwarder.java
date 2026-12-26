package com.apihub.gateway;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.*;

/**
 * Connects to an already validated address, so DNS is not resolved again. Redirects are never
 * followed. HTTP/1.0 is used so the upstream cannot reply with chunked encoding.
 */
public final class Forwarder {
    public record Response(int status, Map<String, String> headers, byte[] body) {}
    private static final int MAX_BODY = 2_000_000, MAX_HEAD = 32_000;

    private final int timeoutMillis;
    public Forwarder(int timeoutMillis) { this.timeoutMillis = timeoutMillis; }

    public Response send(InetAddress address, URI target, String method, Map<String, String> headers, byte[] body) throws IOException {
        boolean tls = target.getScheme().equalsIgnoreCase("https");
        int port = target.getPort() != -1 ? target.getPort() : tls ? 443 : 80;
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        try (var plain = new Socket()) {
            plain.connect(new InetSocketAddress(address, port), timeoutMillis);
            plain.setSoTimeout(timeoutMillis);
            Socket socket = plain;
            if (tls) {
                var secure = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(plain, target.getHost(), port, true);
                var parameters = secure.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS"); // verify the certificate matches the host
                secure.setSSLParameters(parameters);
                socket = secure;
            }
            var path = target.getRawPath().isEmpty() ? "/" : target.getRawPath();
            var head = new StringBuilder();
            line(head, method + " " + path + (target.getRawQuery() == null ? "" : "?" + target.getRawQuery()) + " HTTP/1.0");
            line(head, "Host: " + target.getRawAuthority());
            headers.forEach((k, v) -> line(head, k + ": " + v));
            line(head, "Content-Length: " + body.length);
            line(head, "Connection: close");
            var out = socket.getOutputStream();
            out.write((head + "\r\n").getBytes(StandardCharsets.ISO_8859_1));
            out.write(body);
            out.flush();
            return read(new BufferedInputStream(socket.getInputStream()), method, deadline);
        }
    }

    private static void line(StringBuilder to, String text) {
        if (text.indexOf('\r') >= 0 || text.indexOf('\n') >= 0) throw new IllegalArgumentException("Line break in request");
        to.append(text).append("\r\n");
    }

    private Response read(InputStream in, String method, long deadline) throws IOException {
        var budget = new int[] {MAX_HEAD};
        var status = readLine(in, budget, deadline).split(" ", 3);
        if (status.length < 2 || !status[0].startsWith("HTTP/1.") || !status[1].matches("[2-5]\\d\\d"))
            throw new IOException("Bad upstream response");
        var headers = new HashMap<String, String>();
        for (var l = readLine(in, budget, deadline); !l.isEmpty(); l = readLine(in, budget, deadline)) {
            int colon = l.indexOf(':');
            if (colon > 0) headers.put(l.substring(0, colon).toLowerCase(Locale.ROOT), l.substring(colon + 1).trim());
        }
        int code = Integer.parseInt(status[1]);
        long length = -1;
        try { if (headers.containsKey("content-length")) length = Long.parseLong(headers.get("content-length")); }
        catch (NumberFormatException e) { throw new IOException("Bad upstream response"); }
        if (method.equals("HEAD") || code == 204 || code == 304) length = 0;
        if (length > MAX_BODY) throw new IOException("Upstream response too large");
        var body = new ByteArrayOutputStream();
        var chunk = new byte[8192];
        while (length < 0 || body.size() < length) {
            int n = in.read(chunk, 0, length < 0 ? chunk.length : (int) Math.min(chunk.length, length - body.size()));
            if (n < 0) break;
            body.write(chunk, 0, n);
            if (body.size() > MAX_BODY) throw new IOException("Upstream response too large");
            check(deadline);
        }
        if (length > body.size()) throw new IOException("Upstream response cut short");
        return new Response(code, headers, body.toByteArray());
    }

    private static String readLine(InputStream in, int[] budget, long deadline) throws IOException {
        var text = new StringBuilder();
        for (int c = in.read(); c != '\n'; c = in.read()) {
            if (c < 0 || --budget[0] < 0) throw new IOException("Bad upstream response");
            if (c != '\r') text.append((char) c);
            check(deadline);
        }
        return text.toString();
    }

    private static void check(long deadline) throws SocketTimeoutException {
        if (System.nanoTime() > deadline) throw new SocketTimeoutException("Upstream too slow");
    }
}
