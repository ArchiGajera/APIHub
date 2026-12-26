package com.apihub.catalog;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name = "api_versions")
public class ApiVersion {
    @Id UUID id = UUID.randomUUID();
    @Column(name = "api_id") UUID apiId;
    String version;
    @Column(name = "base_url") String baseUrl;
}
