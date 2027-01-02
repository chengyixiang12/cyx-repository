package com.soft.security.filter;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.security.api.GatewaySecurityUser;
import com.soft.security.api.PrincipalResolver;
import com.soft.security.api.SecurityUser;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link GatewayIdentityAuthenticationFilter} 主体解析与失败行为测试。
 *
 * @author cyx
 */
class GatewayIdentityAuthenticationFilterTest {

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private AtomicReference<Authentication> capturedAuthentication;
    private AtomicBoolean chainInvoked;
    private FilterChain chain;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        request = new MockHttpServletRequest("GET", "/test");
        request.addHeader(GatewayIdentityConstant.HEADER_USER_ID, "42");
        request.addHeader(GatewayIdentityConstant.HEADER_USER_NAME, "alice");
        response = new MockHttpServletResponse();
        capturedAuthentication = new AtomicReference<>();
        chainInvoked = new AtomicBoolean(false);
        chain = (req, res) -> {
            chainInvoked.set(true);
            capturedAuthentication.set(SecurityContextHolder.getContext().getAuthentication());
        };
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void principalResolverBuildsSecurityContext() throws Exception {
        SecurityUser expected = new GatewaySecurityUser(42L, "alice",
                List.of(new SimpleGrantedAuthority("role_admin")));
        PrincipalResolver resolver = (userId, username) -> expected;
        ObjectProvider<PrincipalResolver> resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenReturn(Stream.of(resolver));

        filter(resolverProvider).doFilter(request, response, chain);

        assertEquals(HttpStatus.OK.value(), response.getStatus());
        assertTrue(chainInvoked.get());
        SecurityUser principal = assertInstanceOf(SecurityUser.class, capturedAuthentication.get().getPrincipal());
        assertEquals(42L, principal.getId());
        assertEquals("alice", principal.getUsername());
        assertEquals(List.of("role_admin"), principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList());
        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "过滤器退出后应清空安全上下文");
    }

    @Test
    @SuppressWarnings("unchecked")
    void nullFromResolverIsRejected() throws Exception {
        ObjectProvider<PrincipalResolver> resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenReturn(Stream.of((PrincipalResolver) (id, name) -> null));

        filter(resolverProvider).doFilter(request, response, chain);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus());
        assertFalse(chainInvoked.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void exceptionFromResolverIsRejected() throws Exception {
        ObjectProvider<PrincipalResolver> resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenReturn(Stream.of((PrincipalResolver) (id, name) -> {
            throw new IllegalStateException("redis down");
        }));

        filter(resolverProvider).doFilter(request, response, chain);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus());
        assertFalse(chainInvoked.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void missingPrincipalResolverIsRejected() throws Exception {
        ObjectProvider<PrincipalResolver> resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenReturn(Stream.empty());

        filter(resolverProvider).doFilter(request, response, chain);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus());
        assertFalse(chainInvoked.get());
    }

    @Test
    @SuppressWarnings("unchecked")
    void incompleteIdentityHeadersAreRejected() throws Exception {
        ObjectProvider<PrincipalResolver> resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenReturn(Stream.of((PrincipalResolver) (id, name) ->
                new GatewaySecurityUser(id, name, List.of())));
        MockHttpServletRequest incomplete = new MockHttpServletRequest("GET", "/test");
        incomplete.addHeader(GatewayIdentityConstant.HEADER_USER_ID, "42");

        filter(resolverProvider).doFilter(incomplete, response, chain);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus());
        assertFalse(chainInvoked.get());
    }

    private GatewayIdentityAuthenticationFilter filter(ObjectProvider<PrincipalResolver> resolverProvider) {
        return new GatewayIdentityAuthenticationFilter(resolverProvider);
    }
}
