package com.apihub.catalog;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class CategoryController {
    record Category(short id, String name) {}
    private final JdbcClient jdbc;
    CategoryController(JdbcClient jdbc) { this.jdbc = jdbc; }

    @GetMapping("/api/v1/marketplace/categories")
    List<Category> categories() {
        return jdbc.sql("SELECT id, name FROM api_categories ORDER BY name")
            .query((rs, n) -> new Category(rs.getShort("id"), rs.getString("name"))).list();
    }
}
