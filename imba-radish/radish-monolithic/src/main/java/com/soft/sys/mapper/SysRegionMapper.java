package com.soft.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.soft.sys.entity.SysRegion;
import com.soft.sys.model.request.GetRegionsDTO;
import com.soft.sys.model.vo.RegionTreeVO;
import com.soft.sys.model.vo.RegionVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 针对表【sys_region】的数据库操作Mapper
 *
 * @author cyx
 * @date 2026-12-18
 */
public interface SysRegionMapper extends BaseMapper<SysRegion> {

    /**
     * 查询层级不超过 maxLevel 的全部区划（用于内存组树）
     */
    List<RegionTreeVO> getRegionList(@Param("maxLevel") Integer maxLevel);

    /**
     * 查询直接下级；parentId 为 null 时查顶级区划
     */
    List<RegionTreeVO> getChildren(@Param("parentId") Long parentId);

    RegionVO getRegion(@Param("id") Long id);

    IPage<RegionVO> getRegions(@Param("page") IPage<RegionVO> page,
                               @Param("request") GetRegionsDTO request);

    List<Long> getChildRegionIds(@Param("regionIds") List<Long> regionIds);

    Integer getMaxLevel(@Param("ids") List<Long> ids);

    int updateLevelOffset(@Param("ids") List<Long> ids, @Param("offset") Integer offset);
}
