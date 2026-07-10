package com.multitenancy.controller;

import com.multitenancy.service.TenantProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for provisioning new tenant databases.
 */
@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantProvisioningService provisioningService;

    /**
     * Provisions a dedicated PostgreSQL database and registers it for the given tenant.
     *
     * @param tenantId unique tenant identifier
     * @return map containing the tenant ID and {@code CREATED} status
     */
    @PostMapping("/{tenantId}/provision")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> provision(@PathVariable Long tenantId) {
        provisioningService.provisionTenant(tenantId);
        return Map.of("tenantId", tenantId, "status", "CREATED");
    }
}
