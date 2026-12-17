package com.greenboard.investman.multitenancy;

import org.hibernate.cfg.AvailableSettings;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class SchemaMultiTenantConnectionProviderTest {

    @Test
    void customizeForcesHbm2ddlNoneOverAnyEnvironmentValue() {
        Map<String, Object> properties = new HashMap<>(Map.of(AvailableSettings.HBM2DDL_AUTO, "update"));

        new SchemaMultiTenantConnectionProvider(mock(DataSource.class)).customize(properties);

        assertEquals("none", properties.get(AvailableSettings.HBM2DDL_AUTO));
    }
}
