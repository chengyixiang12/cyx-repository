package com.soft.module.security;

import com.soft.sys.internal.PermissionInternalApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link RemotePermissionProvider} 远程权限复用与 fail-closed 测试。
 *
 * @author cyx
 */
@ExtendWith(MockitoExtension.class)
class RemotePermissionProviderTest {

    @Mock
    private PermissionInternalApi permissionInternalApi;

    @InjectMocks
    private RemotePermissionProvider provider;

    @Test
    void delegatesEnabledCodeCheck() {
        when(permissionInternalApi.existEnableCode(List.of("sys_workflow_process_page"))).thenReturn(true);
        assertTrue(provider.existEnableCode(new String[]{"sys_workflow_process_page"}));
    }

    @Test
    void delegatesRolePermissions() {
        when(permissionInternalApi.getPermissionsByRoleCodes(List.of("role_admin")))
                .thenReturn(List.of("sys_workflow_process_page"));
        assertEquals(List.of("sys_workflow_process_page"),
                provider.getPermissionsByRoleCodes(List.of("role_admin")));
    }

    @Test
    void failClosedWhenSystemUnavailable() {
        when(permissionInternalApi.existEnableCode(List.of("a"))).thenThrow(new IllegalStateException("system down"));
        when(permissionInternalApi.getPermissionsByRoleCodes(List.of("role_admin")))
                .thenThrow(new IllegalStateException("system down"));
        assertTrue(provider.existEnableCode(new String[]{"a"}));
        assertEquals(List.of(), provider.getPermissionsByRoleCodes(List.of("role_admin")));
    }

    @Test
    void emptyInputSkipsRemoteCall() {
        assertFalse(provider.existEnableCode(new String[0]));
        assertEquals(List.of(), provider.getPermissionsByRoleCodes(List.of()));
        verifyNoInteractions(permissionInternalApi);
    }
}
