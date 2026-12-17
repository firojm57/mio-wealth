package com.greenboard.investman.multitenancy;

import com.greenboard.investman.repository.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("local")
class TenantMigrationIntegrationTest {

    @Autowired private TenantProvisioningService tenants;
    @Autowired private DataSource dataSource;
    @Autowired private JdbcTemplate jdbc;

    private final String schema = "tenant_it" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

    @AfterEach
    void dropSchema() {
        tenants.dropTenant(schema);
    }

    @Test
    void newSchemaReachesTheLatestTenantVersion() throws IOException {
        tenants.provisionTenant(schema);
        assertThat(currentVersion()).isEqualTo(latestScriptVersion());
    }

    @Test
    void newSchemaClassifiesByCategoryOnlyWithNoTags() {
        tenants.provisionTenant(schema);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'tag'",
                Integer.class, schema)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_schema = ? AND column_name = 'tags'",
                Integer.class, schema)).isZero();
    }

    @Test
    void unusedTablesAreNotCreated() {
        tenants.provisionTenant(schema);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'expense'",
                Integer.class, schema)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'financial_category'",
                Integer.class)).isZero();
    }

    @Test
    void failingMigrationLeavesTheSchemaAsItWasAndStopsMigrateAll() {
        tenants.provisionTenant(schema);
        String before = currentVersion();
        UserRepository users = mock(UserRepository.class);
        when(users.findAllTenantSchemas()).thenReturn(List.of(schema));
        TenantProvisioningService broken = new TenantProvisioningService(dataSource, users,
                new String[]{"classpath:db/migration/tenants", "classpath:db/broken-tenant"});

        assertThatThrownBy(broken::migrateAllTenants)
                .hasMessage("Tenant migration failed for 1 schema(s): " + schema);
        assertThat(currentVersion()).isEqualTo(before);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'should_not_exist'",
                Integer.class, schema)).isZero();
    }

    private String currentVersion() {
        return jdbc.queryForObject("SELECT version FROM \"" + schema + "\".flyway_schema_history WHERE success ORDER BY installed_rank DESC LIMIT 1",
                String.class);
    }

    private static String latestScriptVersion() throws IOException {
        return Arrays.stream(new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/tenants/V*__*.sql"))
                .map(r -> r.getFilename().substring(1, r.getFilename().indexOf("__")))
                .max((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)))
                .orElseThrow();
    }
}
