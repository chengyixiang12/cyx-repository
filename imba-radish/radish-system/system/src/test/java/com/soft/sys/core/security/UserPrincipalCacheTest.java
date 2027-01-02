package com.soft.sys.core.security;

import com.alibaba.fastjson2.JSON;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.security.api.PrincipalData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link UserPrincipalCache} 按 username 写入中性 JSON 与失效测试。
 *
 * @author cyx
 */
@ExtendWith(MockitoExtension.class)
class UserPrincipalCacheTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private UserPrincipalCache cache;

    private PrincipalData sample() {
        PrincipalData data = new PrincipalData();
        data.setId(42L);
        data.setUsername("alice");
        data.setNickname("爱丽丝");
        data.setDeptId(7L);
        data.setPhone("13800000000");
        data.setEmail("a@b.com");
        data.setPassword("secret-hash");
        data.setRoleCodes(List.of("role_admin"));
        data.setEnabled(true);
        return data;
    }

    @Test
    void putWritesPasswordlessNeutralJsonByUsername() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        PrincipalData data = sample();

        cache.put(data, 600L);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(eq(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")),
                jsonCaptor.capture(), eq(600L), eq(TimeUnit.SECONDS));
        String json = jsonCaptor.getValue();
        assertFalse(json.contains("@class"));
        assertFalse(json.contains("secret-hash"));
        assertFalse(json.contains("password"));
        PrincipalData parsed = JSON.parseObject(json, PrincipalData.class);
        assertEquals(42L, parsed.getId());
        assertEquals("alice", parsed.getUsername());
        assertEquals("爱丽丝", parsed.getNickname());
        assertEquals(7L, parsed.getDeptId());
        assertEquals("13800000000", parsed.getPhone());
        assertEquals("a@b.com", parsed.getEmail());
        assertEquals(List.of("role_admin"), parsed.getRoleCodes());
        assertNull(parsed.getPassword());
        assertTrue(parsed.isEnabled());
        // 写入缓存不得修改调用方对象（登录认证仍需原对象中的密码）
        assertEquals("secret-hash", data.getPassword());
    }

    @Test
    void evictDeletesUsernameKey() {
        cache.evict("alice");

        verify(stringRedisTemplate).delete(RedisKeyPrefix.USER_PRINCIPAL.concat("alice"));
    }

    @Test
    void evictIgnoresBlankUsername() {
        cache.evict("");
        cache.evict(null);
        verify(stringRedisTemplate, org.mockito.Mockito.never()).delete(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void getParsesCachedPrincipal() {
        PrincipalData cached = sample().toCacheCopy();
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKeyPrefix.USER_PRINCIPAL.concat("alice")))
                .thenReturn(JSON.toJSONString(cached));

        PrincipalData loaded = cache.get("alice");

        assertNotNull(loaded);
        assertEquals(42L, loaded.getId());
        assertEquals("alice", loaded.getUsername());
        assertNull(loaded.getPassword());
    }

    @Test
    void evictAllDeletesPrincipalPrefixKeys() {
        Set<String> keys = Set.of(RedisKeyPrefix.USER_PRINCIPAL.concat("alice"),
                RedisKeyPrefix.USER_PRINCIPAL.concat("bob"));
        when(stringRedisTemplate.keys(RedisKeyPrefix.USER_PRINCIPAL.getPrefix() + "*")).thenReturn(keys);

        cache.evictAll();

        verify(stringRedisTemplate).delete(keys);
    }
}
