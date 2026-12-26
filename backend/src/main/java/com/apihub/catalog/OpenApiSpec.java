package com.apihub.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/** Structural check of an OpenAPI 3 document (JSON or YAML). $ref values are never fetched. */
final class OpenApiSpec {
    record Operation(String method, String path, String description) {}

    private static final Pattern PATH = Pattern.compile("/(?!.*\\.\\.)[A-Za-z0-9_{}./-]*");
    private static final List<String> METHODS = List.of("get", "post", "put", "patch", "delete");

    static List<Operation> operations(String text) {
        if (text.length() > 500_000) throw bad("The file is larger than 500 KB.");
        JsonNode root;
        try { root = new YAMLMapper().readTree(text); }
        catch (IOException e) { throw bad("The file is not valid JSON or YAML."); }
        if (root == null || !root.path("openapi").asText().startsWith("3.")) throw bad("Only OpenAPI 3.x is supported.");
        if (root.path("info").path("title").asText().isBlank()) throw bad("info.title is missing.");
        var paths = root.path("paths");
        if (!paths.isObject()) throw bad("paths is missing.");
        var result = new ArrayList<Operation>();
        paths.fields().forEachRemaining(entry -> {
            var path = entry.getKey();
            if (path.startsWith("x-")) return;
            if (path.length() > 300 || !PATH.matcher(path).matches()) throw bad("Unsupported path: " + cut(path, 80));
            for (var method : METHODS) {
                var op = entry.getValue().path(method);
                if (op.isObject()) result.add(new Operation(method.toUpperCase(Locale.ROOT), path, cut(op.path("summary").asText(), 500)));
            }
        });
        if (result.isEmpty()) throw bad("No GET, POST, PUT, PATCH or DELETE operations found.");
        if (result.size() > 200) throw bad("More than 200 operations.");
        return result;
    }

    private static String cut(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }
    private static IllegalArgumentException bad(String why) { return new IllegalArgumentException(why); }
}
