package com.apihub.organization;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
    @Query("select o from Organization o join o.members m where key(m) = :userId order by o.name")
    List<Organization> findForMember(UUID userId);
}
