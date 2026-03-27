package com.example.resilientapi.controller;

import com.example.resilientapi.model.TenantResource;
import com.example.resilientapi.service.TenantResourceService;
import com.example.resilientapi.tenant.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api")
public class ResourceController {

    @Autowired
    private TenantResourceService service;

    @PostMapping("/resource")
    public TenantResource createResource(@RequestBody TenantResource resource) {
        return service.save(resource, TenantContext.getTenantId());
    }

    @GetMapping("/resource")
    public CompletableFuture<List<TenantResource>> getResources() {
        return service.getResources(TenantContext.getTenantId());
    }
    
    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
