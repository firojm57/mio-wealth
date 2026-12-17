package com.greenboard.investman.multitenancy;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

/**
 * Brings every tenant schema to the latest tenant migration once all beans exist and before the web server
 * starts, so no request reaches a half-migrated schema. A failure stops start-up.
 */
@Component
public class TenantMigrationStartupRunner implements SmartInitializingSingleton {

    private final TenantProvisioningService tenantProvisioningService;

    public TenantMigrationStartupRunner(TenantProvisioningService tenantProvisioningService) {
        this.tenantProvisioningService = tenantProvisioningService;
    }

    @Override
    public void afterSingletonsInstantiated() {
        tenantProvisioningService.migrateAllTenants();
    }
}
