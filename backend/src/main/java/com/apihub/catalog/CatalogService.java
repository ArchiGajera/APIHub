package com.apihub.catalog;

import com.apihub.common.ApiException;
import com.apihub.gateway.UpstreamUrlValidator;
import com.apihub.organization.OrganizationService;
import java.time.Instant;
import java.util.*;
import java.util.function.UnaryOperator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class CatalogService {
    public record ApiView(UUID id, UUID organizationId, Short categoryId, String slug, String name, String description, ApiStatus status) {}
    public record VersionView(UUID id, String version, String baseUrl) {}
    public record EndpointView(UUID id, String method, String path, String description) {}

    private final JdbcClient jdbc;
    private final ApiRepository apis;
    private final ApiVersionRepository versions;
    private final ApiEndpointRepository endpoints;
    private final OrganizationService organizations;
    private final UpstreamUrlValidator validator;

    CatalogService(ApiRepository apis, ApiVersionRepository versions, ApiEndpointRepository endpoints,
                   OrganizationService organizations, UpstreamUrlValidator validator, JdbcClient jdbc) {
        this.jdbc = jdbc;
        this.apis = apis; this.versions = versions; this.endpoints = endpoints;
        this.organizations = organizations; this.validator = validator;
    }

    public List<ApiView> list(UUID user) {
        var ids = organizations.list(user).stream().map(OrganizationService.Summary::id).toList();
        return apis.findByOrganizationIdInAndDeletedAtIsNullOrderByName(ids).stream().map(this::view).toList();
    }

    public ApiView get(UUID user, UUID id) { return view(owned(user, id)); }

    public ApiView create(UUID user, UUID organizationId, short categoryId, String slug, String name, String description) {
        if (organizations.list(user).stream().noneMatch(o -> o.id().equals(organizationId)))
            throw new ApiException(HttpStatus.NOT_FOUND, "Organization not found.");
        var api = new Api();
        api.organizationId = organizationId;
        api.categoryId = categoryId;
        api.slug = slug;
        api.name = name.trim();
        api.description = description.trim();
        return view(save(() -> apis.saveAndFlush(api), "That slug or category can’t be used."));
    }

    public ApiView update(UUID user, UUID id, short categoryId, String name, String description) {
        var api = owned(user, id);
        transition(api, ApiStatus::changed);
        api.categoryId = categoryId;
        api.name = name.trim();
        api.description = description.trim();
        return view(save(() -> apis.saveAndFlush(api), "That category doesn’t exist."));
    }

    /** Soft delete; the slug stays reserved. */
    public void delete(UUID user, UUID id) {
        var api = owned(user, id);
        if (api.status == ApiStatus.PUBLISHED) throw new ApiException(HttpStatus.CONFLICT, "Unpublish the API first.");
        api.deletedAt = Instant.now();
    }

    public VersionView addVersion(UUID user, UUID apiId, String version, String baseUrl) {
        var api = owned(user, apiId);
        try { validator.validate(baseUrl); }
        catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, e.getMessage()); }
        transition(api, ApiStatus::changed);
        var v = new ApiVersion();
        v.apiId = apiId;
        v.version = version;
        v.baseUrl = baseUrl;
        save(() -> versions.saveAndFlush(v), "That version already exists.");
        return new VersionView(v.id, v.version, v.baseUrl);
    }

    public List<VersionView> versions(UUID user, UUID apiId) {
        owned(user, apiId);
        return versions.findByApiIdOrderByVersion(apiId).stream().map(v -> new VersionView(v.id, v.version, v.baseUrl)).toList();
    }

    public EndpointView addEndpoint(UUID user, UUID apiId, UUID versionId, String method, String path, String description) {
        var api = owned(user, apiId);
        version(apiId, versionId);
        transition(api, ApiStatus::changed);
        var e = new ApiEndpoint();
        e.versionId = versionId;
        e.method = method;
        e.path = path;
        e.description = description;
        save(() -> endpoints.saveAndFlush(e), "That endpoint already exists.");
        return new EndpointView(e.id, e.method, e.path, e.description);
    }

    public List<EndpointView> endpoints(UUID user, UUID apiId, UUID versionId) {
        owned(user, apiId);
        version(apiId, versionId);
        return endpoints.findByVersionIdOrderByPath(versionId).stream()
            .map(e -> new EndpointView(e.id, e.method, e.path, e.description)).toList();
    }

    /** Adds operations that are not there yet and keeps the document. */
    public int importSpec(UUID user, UUID apiId, UUID versionId, String spec) {
        var api = owned(user, apiId);
        version(apiId, versionId);
        List<OpenApiSpec.Operation> operations;
        try { operations = OpenApiSpec.operations(spec); }
        catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, e.getMessage()); }
        transition(api, ApiStatus::changed);
        var seen = new HashSet<String>();
        endpoints.findByVersionIdOrderByPath(versionId).forEach(e -> seen.add(e.method + " " + e.path));
        int added = 0;
        for (var op : operations) {
            if (!seen.add(op.method() + " " + op.path())) continue;
            var e = new ApiEndpoint();
            e.versionId = versionId;
            e.method = op.method();
            e.path = op.path();
            e.description = op.description();
            endpoints.save(e);
            added++;
        }
        jdbc.sql("""
                INSERT INTO api_documentation (version_id, spec) VALUES (?, ?)
                ON CONFLICT (version_id) DO UPDATE SET spec = excluded.spec, updated_at = now()""")
            .params(versionId, spec).update();
        return added;
    }

    public void publish(UUID user, UUID id) {
        var api = owned(user, id);
        var ids = versions.findByApiIdOrderByVersion(id).stream().map(v -> v.id).toList();
        if (!endpoints.existsByVersionIdIn(ids)) throw new ApiException(HttpStatus.CONFLICT, "Add an endpoint before publishing.");
        transition(api, ApiStatus::submit);
    }

    public void unpublish(UUID user, UUID id) { transition(owned(user, id), ApiStatus::unpublish); }

    public List<ApiView> pending() { return apis.findByStatusAndDeletedAtIsNull(ApiStatus.PENDING).stream().map(this::view).toList(); }

    public void decide(UUID actor, UUID id, boolean approve) {
        transition(existing(id), s -> s.decide(approve));
        jdbc.sql("INSERT INTO audit_logs (actor_id, action, target) VALUES (?, ?, ?)")
            .params(actor, approve ? "API_APPROVED" : "API_REJECTED", id.toString()).update();
    }

    private Api existing(UUID id) {
        return apis.findById(id).filter(a -> a.deletedAt == null)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "API not found."));
    }

    /** 404 for other organizations' APIs. */
    private Api owned(UUID user, UUID id) {
        var api = existing(id);
        if (organizations.list(user).stream().noneMatch(o -> o.id().equals(api.organizationId)))
            throw new ApiException(HttpStatus.NOT_FOUND, "API not found.");
        return api;
    }

    private void version(UUID apiId, UUID versionId) {
        versions.findById(versionId).filter(v -> v.apiId.equals(apiId))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Version not found."));
    }

    private void transition(Api api, UnaryOperator<ApiStatus> move) {
        try { api.status = move.apply(api.status); }
        catch (IllegalStateException e) { throw new ApiException(HttpStatus.CONFLICT, e.getMessage()); }
    }

    private <T> T save(java.util.function.Supplier<T> action, String conflict) {
        try { return action.get(); }
        catch (DataIntegrityViolationException e) { throw new ApiException(HttpStatus.CONFLICT, conflict); }
    }

    private ApiView view(Api a) { return new ApiView(a.id, a.organizationId, a.categoryId, a.slug, a.name, a.description, a.status); }
}
