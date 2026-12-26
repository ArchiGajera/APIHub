package com.apihub.catalog;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UpdateTimestamp;

@Entity @Table(name = "apis")
public class Api {
    @Id UUID id = UUID.randomUUID();
    @Column(name = "organization_id") UUID organizationId;
    @Column(name = "category_id") Short categoryId;
    String slug;
    String name;
    String description;
    @Enumerated(EnumType.STRING) ApiStatus status = ApiStatus.DRAFT;
    @Column(name = "deleted_at") Instant deletedAt;
    @UpdateTimestamp @Column(name = "updated_at") Instant updatedAt;
}
