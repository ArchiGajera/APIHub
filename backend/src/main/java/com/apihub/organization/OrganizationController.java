package com.apihub.organization;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/organizations")
public class OrganizationController {
    record Name(@NotBlank @Size(max = 120) String name) {}
    record Invite(@NotBlank @Email String email) {}

    private final OrganizationService service;
    OrganizationController(OrganizationService service) { this.service = service; }

    private static UUID user(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    @GetMapping List<OrganizationService.Summary> list(@AuthenticationPrincipal Jwt jwt) { return service.list(user(jwt)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    OrganizationService.Summary create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Name body) {
        return service.create(user(jwt), body.name());
    }

    @GetMapping("/{id}")
    OrganizationService.Detail get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { return service.get(user(jwt), id); }

    @PutMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Name body) {
        service.rename(user(jwt), id, body.name());
    }

    @PostMapping("/{id}/members") @ResponseStatus(HttpStatus.NO_CONTENT)
    void addMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Invite body) {
        service.addMember(user(jwt), id, body.email());
    }
}
