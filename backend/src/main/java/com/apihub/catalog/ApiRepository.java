package com.apihub.catalog;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiRepository extends JpaRepository<Api, UUID> {
    List<Api> findByOrganizationIdInAndDeletedAtIsNullOrderByName(Collection<UUID> ids);
    List<Api> findByStatusAndDeletedAtIsNull(ApiStatus status);
}
