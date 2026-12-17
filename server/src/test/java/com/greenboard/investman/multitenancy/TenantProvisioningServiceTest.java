package com.greenboard.investman.multitenancy;

import com.greenboard.investman.repository.user.UserRepository;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TenantProvisioningServiceTest {

    @Test
    void triesEverySchemaThenFailsOnceNamingTheBrokenOne() {
        UserRepository users = mock(UserRepository.class);
        when(users.findAllTenantSchemas()).thenReturn(List.of("tenant_a", "tenant_b", "tenant_c"));
        TenantProvisioningService service = spy(new TenantProvisioningService(mock(DataSource.class), users, new String[]{"x"}));
        doNothing().when(service).migrateTenant("tenant_a");
        doThrow(new IllegalStateException("boom")).when(service).migrateTenant("tenant_b");
        doNothing().when(service).migrateTenant("tenant_c");

        assertThatThrownBy(service::migrateAllTenants)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Tenant migration failed for 1 schema(s): tenant_b");
        verify(service).migrateTenant("tenant_a");
        verify(service).migrateTenant("tenant_c");
    }
}
