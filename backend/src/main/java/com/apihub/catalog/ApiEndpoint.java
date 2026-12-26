package com.apihub.catalog;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name = "api_endpoints")
public class ApiEndpoint {
    @Id UUID id = UUID.randomUUID();
    @Column(name = "version_id") UUID versionId;
    String method;
    String path;
    String description;
}
