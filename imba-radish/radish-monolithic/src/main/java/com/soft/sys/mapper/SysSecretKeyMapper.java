package com.soft.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.soft.sys.entity.SysSecretKey;
import com.soft.sys.model.request.GetSecretKeyListDTO;
import com.soft.sys.model.vo.SysSecretKeyVO;
import org.apache.ibatis.annotations.Param;

/**
* @author cyq
* @description 针对表【sys_secret_key】的数据库操作Mapper
* @createDate 2024-11-26 16:19:51
* @Entity com.soft.base.entity.SecretKey
*/
public interface SysSecretKeyMapper extends BaseMapper<SysSecretKey> {

    String getPublicKey(@Param("type") Integer type);

    String getPrivateKey(@Param("type") Integer type);

    IPage<SysSecretKeyVO> getSecretKeyList(@Param("page") IPage<SysSecretKeyVO> page,
                                           @Param("request") GetSecretKeyListDTO request);
}
