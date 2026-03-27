package com.example.resilientapi.repository;

import com.example.resilientapi.model.TenantResource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TenantResourceRepository extends JpaRepository<TenantResource, Long> {
    List<TenantResource> findByTenantId(String tenantId);
}
