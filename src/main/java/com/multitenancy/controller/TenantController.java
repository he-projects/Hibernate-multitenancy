package com.multitenancy.controller;

import com.multitenancy.service.TenantProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantProvisioningService provisioningService;

    @PostMapping("/{tenantId}/provision")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> provision(@PathVariable Long tenantId) {
        provisioningService.provisionTenant(tenantId);
        return Map.of("tenantId", tenantId, "status", "CREATED");
    }
}
