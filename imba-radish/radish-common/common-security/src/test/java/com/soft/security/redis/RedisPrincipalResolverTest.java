package com.soft.security.redis;

import com.alibaba.fastjson2.JSON;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.security.api.PrincipalData;
import com.soft.security.api.SecurityUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * 通用 {@link RedisPrincipalResolver} 按 username 读取主体缓存的解析测试。
 *
 * @author cyx
 */
@ExtendWith(MockitoExtension.class)
class RedisPrincipalResolverTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private RedisPrincipalResolver resolver;

    private PrincipalData sample() {
        PrincipalData data = new PrincipalData();
        data.setId(42L);
        data.setUsername("alice");
        data.setNickname("爱丽丝");
        data.setDeptId(7L);
        data.setPhone("13800000000");
        data.setEmail("a@b.com");
        data.setRoleCodes(List.of("role_admin"));
        data.setEnabled(true);
        return data;
    }

    private String cachedJson(PrincipalData data) {
        return JSON.toJSONString(data.toCacheCopy());
    }

    @Test
    void resolveReturnsCachedPrincipalOnHit() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenReturn(cachedJson(sample()));

        SecurityUser user = resolver.resolve(42L, "alice");

        PrincipalData principal = assertInstanceOf(PrincipalData.class, user);
        assertEquals(42L, principal.getId());
        assertEquals("alice", principal.getUsername());
        assertEquals("爱丽丝", principal.getNickname());
        assertEquals(7L, principal.getDeptId());
        assertEquals("13800000000", principal.getPhone());
        assertEquals("a@b.com", principal.getEmail());
        assertEquals("role_admin", principal.getAuthorities().iterator().next().getAuthority());
        assertNull(principal.getPassword(), "缓存主体不应携带密码");
    }

    @Test
    void resolveRejectsWhenCacheMissing() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        assertNull(resolver.resolve(42L, "alice"));
    }

    @Test
    void resolveRejectsWhenUserIdMismatch() {
        PrincipalData data = sample();
        data.setId(99L);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenReturn(cachedJson(data));

        assertNull(resolver.resolve(42L, "alice"));
    }

    @Test
    void resolveRejectsWhenUsernameMismatch() {
        PrincipalData data = sample();
        data.setUsername("bob");
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenReturn(cachedJson(data));

        assertNull(resolver.resolve(42L, "alice"));
    }

    @Test
    void resolveRejectsWhenDisabled() {
        PrincipalData data = sample();
        data.setEnabled(false);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenReturn(cachedJson(data));

        assertNull(resolver.resolve(42L, "alice"));
    }

    @Test
    void resolveReturnsNullOnRedisFailure() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenThrow(new IllegalStateException("redis down"));

        assertNull(resolver.resolve(42L, "alice"));
    }
}
