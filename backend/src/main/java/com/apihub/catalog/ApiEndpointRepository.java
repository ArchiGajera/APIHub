package com.apihub.catalog;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiEndpointRepository extends JpaRepository<ApiEndpoint, UUID> {
    List<ApiEndpoint> findByVersionIdOrderByPath(UUID versionId);
    boolean existsByVersionIdIn(Collection<UUID> versionIds);
}
