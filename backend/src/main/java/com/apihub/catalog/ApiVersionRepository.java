package com.apihub.catalog;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiVersionRepository extends JpaRepository<ApiVersion, UUID> {
    List<ApiVersion> findByApiIdOrderByVersion(UUID apiId);
}
