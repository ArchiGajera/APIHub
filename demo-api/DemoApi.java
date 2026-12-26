import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Deterministic demonstration data only. */
public class DemoApi {
    static final List<String> CITIES = List.of("Ahmedabad", "Surat", "Mumbai");

    public static void main(String[] args) throws IOException {
        var server = HttpServer.create(new InetSocketAddress(9000), 0);
        server.createContext("/", x -> {
            var path = x.getRequestURI().getPath();
            var query = x.getRequestURI().getRawQuery();
            var asked = query != null && query.startsWith("city=") ? URLDecoder.decode(query.substring(5), StandardCharsets.UTF_8) : "";
            var city = CITIES.stream().filter(c -> c.equalsIgnoreCase(asked)).findFirst().orElse(null);
            int status = 200;
            String body;
            if (!x.getRequestMethod().equals("GET")) { status = 405; body = "{\"error\":\"GET only\"}"; }
            else if (path.equals("/weather/cities")) body = "{\"cities\":[\"" + String.join("\",\"", CITIES) + "\"]}";
            else if ((path.equals("/weather/current") || path.equals("/weather/forecast")) && city == null) { status = 404; body = "{\"error\":\"Unknown city\"}"; }
            else if (path.equals("/weather/current")) body = "{\"city\":\"" + city + "\",\"temperature\":28,\"condition\":\"Clear\",\"humidity\":55,\"source\":\"APIHub Demo Weather API\"}";
            else if (path.equals("/weather/forecast")) body = "{\"city\":\"" + city + "\",\"days\":[28,29,27],\"source\":\"APIHub Demo Weather API\"}";
            else { status = 404; body = "{\"error\":\"Not found\"}"; }
            var bytes = body.getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type", "application/json");
            x.sendResponseHeaders(status, bytes.length);
            try (var out = x.getResponseBody()) { out.write(bytes); }
        });
        server.start();
    }
}
