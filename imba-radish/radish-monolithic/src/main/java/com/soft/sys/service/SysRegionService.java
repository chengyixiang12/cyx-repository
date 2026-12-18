package com.soft.sys.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.soft.sys.entity.SysRegion;
import com.soft.sys.model.request.EditRegionDTO;
import com.soft.sys.model.request.GetRegionsDTO;
import com.soft.sys.model.request.ImportRegionDTO;
import com.soft.sys.model.request.SaveRegionDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.RegionImportResultVO;
import com.soft.sys.model.vo.RegionTreeVO;
import com.soft.sys.model.vo.RegionVO;

import java.util.List;

/**
 * 针对表【sys_region】的数据库操作Service
 *
 * @author cyx
 * @date 2026-12-18
 */
public interface SysRegionService extends IService<SysRegion> {

    /**
     * 区划树（从 parentId 向下，最多 maxLevel 层；parentId 为空返回全部顶级）
     */
    List<RegionTreeVO> getRegionTree(Long parentId, Integer maxLevel);

    /**
     * 直接下级列表（parentId 为空查顶级），用于懒加载
     */
    List<RegionTreeVO> getChildren(Long parentId);

    PageVO<RegionVO> getRegions(GetRegionsDTO request);

    RegionVO getRegion(Long id);

    void saveRegion(SaveRegionDTO request);

    void editRegion(EditRegionDTO request);

    void deleteRegion(Long id);

    /**
     * 批量导入（按编码 upsert，父级先于子级处理）
     */
    RegionImportResultVO importRegions(List<ImportRegionDTO> list);
}
