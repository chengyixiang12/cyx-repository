package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.BaseConstant;
import com.soft.common.constants.DictConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.sys.entity.SysSecretKey;
import com.soft.sys.entity.SysUser;
import com.soft.common.exception.GlobalException;
import com.soft.sys.mapper.SysSecretKeyMapper;
import com.soft.sys.mapper.SysUsersMapper;
import com.soft.sys.model.request.EditSecretKeyDTO;
import com.soft.sys.model.request.GetSecretKeyDTO;
import com.soft.sys.model.request.GenerateKeyDTO;
import com.soft.sys.model.request.GetSecretKeyListDTO;
import com.soft.sys.model.request.UpdateSecretKeyStatusDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.SecretKeyDetailVO;
import com.soft.sys.model.vo.SysSecretKeyVO;
import com.soft.sys.service.SecretKeyService;
import com.soft.sys.service.SysDictDataService;
import com.soft.common.utils.AESUtil;
import com.soft.common.utils.RSAUtil;
import com.soft.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
* @author cyq
* @description 针对表【sys_secret_key】的数据库操作Service实现
* @createDate 2024-11-26 16:19:51
*/
@Service
@Slf4j
@RequiredArgsConstructor
public class SecretKeyServiceImpl extends ServiceImpl<SysSecretKeyMapper, SysSecretKey>
    implements SecretKeyService{

    private final SysSecretKeyMapper sysSecretKeyMapper;

    private final SysUsersMapper sysUsersMapper;

    private final RedisTemplate<String, Object> redisTemplate;

    private final SysDictDataService sysDictDataService;

    private final PasswordEncoder passwordEncoder;

    private final CacheManager cacheManager;

    @Cacheable(cacheNames = RedisKeyPrefix.RSA_PUBLIC_KEY_CACHE_NAME, key = "#type")
    @Override
    public String getPublicKey(Integer type) {
        return sysSecretKeyMapper.getPublicKey(type);
    }

    @Cacheable(cacheNames = RedisKeyPrefix.RSA_PRIVATE_KEY_CACHE_NAME, key = "#type")
    @Override
    public String getPrivateKey(Integer type) {
        return sysSecretKeyMapper.getPrivateKey(type);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generateKey(GenerateKeyDTO request) throws NoSuchAlgorithmException {
        // 密钥用途类型从字典校验，防止前端传入非法 value 落库
        if (request.getType() == null
                || sysDictDataService.getDictDataByValue(String.valueOf(request.getType()), DictConstant.KEY_TYPE) == null) {
            throw new GlobalException("未知的密钥用途类型");
        }

        String privateKey = null;
        String publicKey = null;
        switch (request.getSecretType()) {
            case BaseConstant.SecretType.SECRET_TYPE_RSA: {
                Map<String, String> generate = RSAUtil.generate();
                privateKey = generate.get("privateKey");
                publicKey = generate.get("publicKey");
            }
            break;
            case BaseConstant.SecretType.SECRET_TYPE_AES: {
                privateKey = AESUtil.generate();
                // AES 无需公钥，publicKey 保持 null
            }
            break;
            default:
                throw new GlobalException("未知的密钥类型");
        }
        Integer type = request.getType();
        SysSecretKey sysSecretKey = new SysSecretKey();
        sysSecretKey.setPrivateKey(privateKey);
        sysSecretKey.setSecretType(request.getSecretType());
        sysSecretKey.setPublicKey(publicKey);
        sysSecretKey.setType(request.getType());
        sysSecretKey.setDescription(request.getDescription());
        // 新生成的密钥默认启用
        sysSecretKey.setStatus(BaseConstant.Status.STATUS_ENABLE);
        sysSecretKeyMapper.insert(sysSecretKey);

        // 同一用途仅保留一个启用密钥：新密钥启用后自动停用同用途旧密钥（密钥轮换）
        disableOtherEnabledKeys(type, sysSecretKey.getId());
        clearKeyCache(type);
    }

    /**
     * 启动兜底：按登录取密钥的同等条件（del_flag=0、status=1、type=登录密码用途、RSA 类型、
     * 公私钥均非空）检查现有数据，缺失时自动生成一枚 RSA 登录密钥。
     * <p>不依赖字典数据，避免字典被误删导致初始化失败；生成后停用同用途其它启用密钥并清空缓存，
     * 保证「同一用途仅保留一个启用密钥」的既有语义。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ensureLoginKeyExists() {
        Integer type = BaseConstant.KeyType.LOGIN_PASSWORD_ENCRYPT;
        Long count = sysSecretKeyMapper.selectCount(new LambdaQueryWrapper<SysSecretKey>()
                .eq(SysSecretKey::getType, type)
                .eq(SysSecretKey::getSecretType, BaseConstant.SecretType.SECRET_TYPE_RSA)
                .eq(SysSecretKey::getStatus, BaseConstant.Status.STATUS_ENABLE)
                .eq(SysSecretKey::getDelFlag, BaseConstant.LogicDelete.EXIST)
                .isNotNull(SysSecretKey::getPublicKey)
                .isNotNull(SysSecretKey::getPrivateKey));
        if (count != null && count > 0) {
            return;
        }

        Map<String, String> generated = RSAUtil.generate();
        SysSecretKey key = new SysSecretKey();
        key.setType(type);
        key.setSecretType(BaseConstant.SecretType.SECRET_TYPE_RSA);
        key.setStatus(BaseConstant.Status.STATUS_ENABLE);
        key.setPublicKey(generated.get("publicKey"));
        key.setPrivateKey(generated.get("privateKey"));
        key.setDescription(BaseConstant.KeyType.LOGIN_KEY_DESCRIPTION);
        sysSecretKeyMapper.insert(key);

        disableOtherEnabledKeys(type, key.getId());
        clearKeyCache(type);
        log.info("登录密码 RSA 密钥初始化完成：type={}, id={}", type, key.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(UpdateSecretKeyStatusDTO request) {
        SysSecretKey update = new SysSecretKey();
        update.setId(request.getId());
        update.setStatus(request.getStatus());
        sysSecretKeyMapper.updateById(update);

        SysSecretKey key = sysSecretKeyMapper.selectById(request.getId());
        if (key == null) {
            return;
        }
        // 同一用途仅保留一个启用密钥，避免读取公钥/私钥时匹配到多条
        if (BaseConstant.Status.STATUS_ENABLE.equals(request.getStatus())) {
            disableOtherEnabledKeys(key.getType(), key.getId());
        }
        clearKeyCache(key.getType());
    }

    @Override
    public SecretKeyDetailVO getKeyDetail(GetSecretKeyDTO request) {
        Long userId = SecurityUtil.getUserInfo().getId();
        String failKey = RedisKeyPrefix.SECRET_KEY_PWD_FAIL.getPrefix() + userId;
        Object cachedFail = redisTemplate.opsForValue().get(failKey);
        if (cachedFail != null && Long.parseLong(cachedFail.toString()) >= BaseConstant.MAX_SECRET_KEY_PWD_FAIL) {
            throw new GlobalException("密码错误次数过多，请10分钟后再试");
        }

        // 复用登录密码校验：密码由登录公钥 RSA 加密传输，服务端用对应私钥解密后与当前用户密码比对
        boolean matched;
        try {
            String privateKey = getPrivateKey(BaseConstant.KeyType.LOGIN_PASSWORD_ENCRYPT);
            String plainPassword = RSAUtil.decrypt(request.getPassword(), privateKey);
            SysUser currentUser = sysUsersMapper.selectById(userId);
            matched = currentUser != null && passwordEncoder.matches(plainPassword, currentUser.getPassword());
        } catch (Exception e) {
            matched = false;
        }
        if (!matched) {
            Long failTimes = redisTemplate.opsForValue().increment(failKey);
            redisTemplate.expire(failKey, 10, TimeUnit.MINUTES);
            long remaining = BaseConstant.MAX_SECRET_KEY_PWD_FAIL - (failTimes == null ? 1 : failTimes);
            throw new GlobalException(remaining > 0 ? "密码错误，您还可以尝试" + remaining + "次" : "密码错误次数过多，请10分钟后再试");
        }
        redisTemplate.delete(failKey);

        SysSecretKey key = sysSecretKeyMapper.selectById(request.getId());
        if (key == null) {
            throw new GlobalException("密钥不存在");
        }
        SecretKeyDetailVO vo = new SecretKeyDetailVO();
        vo.setSecretType(key.getSecretType());
        vo.setPublicKey(key.getPublicKey());
        vo.setPrivateKey(key.getPrivateKey());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editKey(EditSecretKeyDTO request) {
        SysSecretKey old = sysSecretKeyMapper.selectById(request.getId());

        SysSecretKey update = new SysSecretKey();
        update.setId(request.getId());
        update.setType(request.getType());
        update.setDescription(request.getDescription());
        sysSecretKeyMapper.updateById(update);

        // 用途类型可能变更，原用途与新用途的密钥缓存都要清空
        if (old != null) {
            clearKeyCache(old.getType());
        }
        clearKeyCache(request.getType());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteKey(Long id) {
        SysSecretKey key = sysSecretKeyMapper.selectById(id);
        sysSecretKeyMapper.deleteById(id);
        if (key != null) {
            clearKeyCache(key.getType());
        }
    }

    /**
     * 停用同用途下除指定主键外的其它启用密钥
     */
    private void disableOtherEnabledKeys(Integer type, Long keepId) {
        sysSecretKeyMapper.update(null, new LambdaUpdateWrapper<SysSecretKey>()
                .set(SysSecretKey::getStatus, BaseConstant.Status.STATUS_BAN)
                .eq(SysSecretKey::getType, type)
                .eq(SysSecretKey::getStatus, BaseConstant.Status.STATUS_ENABLE)
                .ne(keepId != null, SysSecretKey::getId, keepId));
    }

    /**
     * 清空 Redis 中缓存的该用途类型密钥（公钥/私钥）
     * <p>通过 Spring Cache 的 CacheManager 按缓存名驱逐，避免手工拼接 key 与
     * {@code @Cacheable} 默认 {@code cacheName::key} 规则不一致导致缓存未清理。</p>
     */
    private void clearKeyCache(Integer type) {
        if (type == null) {
            return;
        }
        Cache publicCache = cacheManager.getCache(RedisKeyPrefix.RSA_PUBLIC_KEY_CACHE_NAME);
        if (publicCache != null) {
            publicCache.evict(type);
        }
        Cache privateCache = cacheManager.getCache(RedisKeyPrefix.RSA_PRIVATE_KEY_CACHE_NAME);
        if (privateCache != null) {
            privateCache.evict(type);
        }
    }

    @Override
    public PageVO<SysSecretKeyVO> getSecretKeyList(GetSecretKeyListDTO request) {
        Page<SysSecretKeyVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<SysSecretKeyVO> result = sysSecretKeyMapper.getSecretKeyList(page, request);

        PageVO<SysSecretKeyVO> pageVo = new PageVO<>();
        pageVo.setTotal(result.getTotal());
        pageVo.setRecords(result.getRecords());
        return pageVo;
    }
}




