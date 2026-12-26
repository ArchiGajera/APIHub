package com.apihub.organization;

import jakarta.persistence.*;
import java.util.*;

@Entity @Table(name = "organizations")
public class Organization {
    @Id UUID id = UUID.randomUUID();
    String name;
    @ElementCollection
    @CollectionTable(name = "organization_members", joinColumns = @JoinColumn(name = "organization_id"))
    @MapKeyColumn(name = "user_id")
    @Column(name = "member_role")
    Map<UUID, String> members = new HashMap<>();
}
