package com.apihub.auth;

import jakarta.persistence.*;
import java.util.*;

@Entity @Table(name = "users")
public class User {
    @Id UUID id = UUID.randomUUID();
    String name;
    String email;
    @Column(name = "password_hash") String passwordHash;
    String status = "ACTIVE";
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role_id") Set<Short> roleIds = new HashSet<>();

    /** Highest role; ids match V1__roles.sql. */
    String role() {
        return roleIds.contains((short) 1) ? "ADMIN" : roleIds.contains((short) 2) ? "PROVIDER" : "CONSUMER";
    }
}
