package com.apihub.marketplace;

import com.apihub.common.ApiException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

/** Public, read-only. Only published APIs; upstream base URLs are never returned. */
@RestController @RequestMapping("/api/v1/marketplace/apis")
public class MarketplaceController {
    record Item(UUID id, String name, String description, String category, String provider) {}
    record Page(List<Item> items, int page, int size, long total) {}
    record Endpoint(String version, String method, String path, String description) {}
    record Documentation(String version, String spec, String updatedAt) {}
    record Detail(Item api, String slug, List<Endpoint> endpoints) {}

    private final JdbcClient jdbc;
    private final String listSql;

    MarketplaceController(JdbcClient jdbc) throws IOException {
        this.jdbc = jdbc;
        this.listSql = new ClassPathResource("sql/marketplace_list.sql").getContentAsString(StandardCharsets.UTF_8);
    }

    private static Item item(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Item(rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
            rs.getString("category"), rs.getString("provider"));
    }

    @GetMapping
    Page list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") short category,
              @RequestParam(defaultValue = "newest") String sort, @RequestParam(defaultValue = "0") int page) {
        int safePage = Math.clamp(page, 0, 10_000);
        var total = new long[1]; // 0 when the page is past the end
        var items = jdbc.sql(listSql).param("q", q).param("category", category).param("sort", sort).param("page", safePage)
            .query((rs, n) -> { total[0] = rs.getLong("total"); return item(rs); }).list();
        return new Page(items, safePage, 24, total[0]);
    }

    @GetMapping("/{id}")
    Detail get(@PathVariable UUID id) {
        var found = jdbc.sql("""
                SELECT a.id, a.name, a.description, a.slug, c.name AS category, o.name AS provider
                FROM apis a JOIN api_categories c ON c.id = a.category_id JOIN organizations o ON o.id = a.organization_id
                WHERE a.id = ? AND a.status = 'PUBLISHED' AND a.deleted_at IS NULL""")
            .param(id).query((rs, n) -> new Detail(item(rs), rs.getString("slug"), List.of())).optional()
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "API not found."));
        var endpoints = jdbc.sql("""
                SELECT v.version, e.method, e.path, e.description FROM api_versions v
                JOIN api_endpoints e ON e.version_id = v.id WHERE v.api_id = ? ORDER BY v.version, e.path, e.method""")
            .param(id).query((rs, n) -> new Endpoint(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4))).list();
        return new Detail(found.api(), found.slug(), endpoints);
    }

    @GetMapping("/{id}/documentation")
    List<Documentation> documentation(@PathVariable UUID id) {
        var exists = jdbc.sql("""
                SELECT 1 FROM apis WHERE id = ? AND status = 'PUBLISHED' AND deleted_at IS NULL""")
            .param(id).query(Integer.class).optional();
        if (exists.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "API not found.");
        return jdbc.sql("""
                SELECT v.version, d.spec, d.updated_at::text FROM api_versions v
                JOIN api_documentation d ON d.version_id = v.id
                WHERE v.api_id = ? ORDER BY v.version""")
            .param(id).query((rs, n) -> new Documentation(rs.getString(1), rs.getString(2), rs.getString(3))).list();
    }
}
