package com.soft.sys.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.soft.sys.entity.SysSecretKey;
import com.soft.sys.model.request.EditSecretKeyDTO;
import com.soft.sys.model.request.GetSecretKeyDTO;
import com.soft.sys.model.request.GenerateKeyDTO;
import com.soft.sys.model.request.GetSecretKeyListDTO;
import com.soft.sys.model.request.UpdateSecretKeyStatusDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.SecretKeyDetailVO;
import com.soft.sys.model.vo.SysSecretKeyVO;

import java.security.NoSuchAlgorithmException;

/**
* @author cyq
* @description 针对表【sys_secret_key】的数据库操作Service
* @createDate 2024-11-26 16:19:51
*/
public interface SecretKeyService extends IService<SysSecretKey> {

    String getPublicKey(Integer type);

    String getPrivateKey(Integer type);

    void generateKey(GenerateKeyDTO request) throws NoSuchAlgorithmException;

    /**
     * 启动兜底：确保存在一枚可用的登录密码 RSA 密钥，不存在时自动生成
     */
    void ensureLoginKeyExists();

    /**
     * 修改密钥状态（启用/停用），取值对应字典 status
     */
    void updateStatus(UpdateSecretKeyStatusDTO request);

    /**
     * 获取密钥明文（校验当前登录用户密码）
     */
    SecretKeyDetailVO getKeyDetail(GetSecretKeyDTO request);

    /**
     * 编辑密钥（用途类型、描述）
     */
    void editKey(EditSecretKeyDTO request);

    /**
     * 删除密钥
     */
    void deleteKey(Long id);

    PageVO<SysSecretKeyVO> getSecretKeyList(GetSecretKeyListDTO request);
}
