package com.apihub.organization;

import com.apihub.auth.AuthService;
import com.apihub.common.ApiException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class OrganizationService {
    public record Summary(UUID id, String name, String role) {}
    public record Member(UUID id, String name, String email, String role) {}
    public record Detail(UUID id, String name, String role, List<Member> members) {}

    private final OrganizationRepository repository;
    private final AuthService auth;

    OrganizationService(OrganizationRepository repository, AuthService auth) {
        this.repository = repository; this.auth = auth;
    }

    public Summary create(UUID userId, String name) {
        var org = new Organization();
        org.name = name.trim();
        org.members.put(userId, "OWNER");
        repository.save(org);
        return new Summary(org.id, org.name, "OWNER");
    }

    public List<Summary> list(UUID userId) {
        return repository.findForMember(userId).stream()
            .map(o -> new Summary(o.id, o.name, o.members.get(userId))).toList();
    }

    public Detail get(UUID userId, UUID id) {
        var org = require(userId, id);
        var members = org.members.entrySet().stream().map(e -> {
            var u = auth.me(e.getKey());
            return new Member(u.id(), u.name(), u.email(), e.getValue());
        }).sorted(Comparator.comparing(Member::name)).toList();
        return new Detail(org.id, org.name, org.members.get(userId), members);
    }

    public void rename(UUID userId, UUID id, String name) { requireOwner(userId, id).name = name.trim(); }

    public void addMember(UUID userId, UUID id, String email) {
        var org = requireOwner(userId, id);
        var member = auth.findIdByEmail(email)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account uses that email."));
        if (org.members.putIfAbsent(member, "MEMBER") != null)
            throw new ApiException(HttpStatus.CONFLICT, "That person is already a member.");
    }

    /** 404 for non-members, so organization ids cannot be probed. */
    private Organization require(UUID userId, UUID id) {
        return repository.findById(id).filter(o -> o.members.containsKey(userId))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));
    }

    private Organization requireOwner(UUID userId, UUID id) {
        var org = require(userId, id);
        if (!"OWNER".equals(org.members.get(userId)))
            throw new ApiException(HttpStatus.FORBIDDEN, "Only an owner can do that.");
        return org;
    }
}
