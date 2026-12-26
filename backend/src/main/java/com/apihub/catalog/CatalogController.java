package com.apihub.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1")
public class CatalogController {
    record Create(@NotNull UUID organizationId, short categoryId,
                  @NotNull @Size(max = 60) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*") String slug,
                  @NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 2000) String description) {}
    record Update(short categoryId, @NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 2000) String description) {}
    record NewVersion(@NotNull @Pattern(regexp = "v[0-9]{1,9}") String version, @NotBlank @Size(max = 500) String baseUrl) {}
    record NewEndpoint(@NotNull @Pattern(regexp = "GET|POST|PUT|PATCH|DELETE") String method,
                       @NotNull @Size(max = 300) @Pattern(regexp = "/(?!.*\\.\\.)[A-Za-z0-9_{}./-]*") String path,
                       @Size(max = 500) String description) {}
    record Spec(@NotBlank @Size(max = 500000) String spec) {}
    record Decision(@NotNull Boolean approve) {}

    private final CatalogService service;
    CatalogController(CatalogService service) { this.service = service; }

    private static UUID user(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    @GetMapping("/apis") List<CatalogService.ApiView> list(@AuthenticationPrincipal Jwt j) { return service.list(user(j)); }
    @PostMapping("/apis") @ResponseStatus(HttpStatus.CREATED)
    CatalogService.ApiView create(@AuthenticationPrincipal Jwt j, @Valid @RequestBody Create b) {
        return service.create(user(j), b.organizationId(), b.categoryId(), b.slug(), b.name(), b.description());
    }
    @GetMapping("/apis/{id}") CatalogService.ApiView get(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) { return service.get(user(j), id); }
    @PutMapping("/apis/{id}")
    CatalogService.ApiView update(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @Valid @RequestBody Update b) {
        return service.update(user(j), id, b.categoryId(), b.name(), b.description());
    }
    @DeleteMapping("/apis/{id}") void delete(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) { service.delete(user(j), id); }
    @PostMapping("/apis/{id}/publish") void publish(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) { service.publish(user(j), id); }
    @PostMapping("/apis/{id}/unpublish") void unpublish(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) { service.unpublish(user(j), id); }
    @GetMapping("/apis/{id}/versions")
    List<CatalogService.VersionView> versions(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) { return service.versions(user(j), id); }
    @PostMapping("/apis/{id}/versions")
    CatalogService.VersionView addVersion(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @Valid @RequestBody NewVersion b) {
        return service.addVersion(user(j), id, b.version(), b.baseUrl());
    }
    @GetMapping("/apis/{id}/versions/{versionId}/endpoints")
    List<CatalogService.EndpointView> endpoints(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @PathVariable UUID versionId) {
        return service.endpoints(user(j), id, versionId);
    }
    @PostMapping("/apis/{id}/versions/{versionId}/endpoints")
    CatalogService.EndpointView addEndpoint(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @PathVariable UUID versionId, @Valid @RequestBody NewEndpoint b) {
        return service.addEndpoint(user(j), id, versionId, b.method(), b.path(), b.description());
    }
    @PostMapping("/apis/{id}/versions/{versionId}/openapi")
    Map<String, Integer> importSpec(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @PathVariable UUID versionId, @Valid @RequestBody Spec b) {
        return Map.of("added", service.importSpec(user(j), id, versionId, b.spec()));
    }
    @GetMapping("/admin/apis") List<CatalogService.ApiView> pending() { return service.pending(); }
    @PatchMapping("/admin/apis/{id}/approval") void decide(@AuthenticationPrincipal Jwt j, @PathVariable UUID id, @Valid @RequestBody Decision b) { service.decide(user(j), id, b.approve()); }
}
