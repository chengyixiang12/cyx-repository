package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.exception.GlobalException;
import com.soft.common.utils.TreeCascadeUtil;
import com.soft.sys.entity.SysRegion;
import com.soft.sys.mapper.SysRegionMapper;
import com.soft.sys.model.request.EditRegionDTO;
import com.soft.sys.model.request.GetRegionsDTO;
import com.soft.sys.model.request.ImportRegionDTO;
import com.soft.sys.model.request.SaveRegionDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.RegionImportResultVO;
import com.soft.sys.model.vo.RegionTreeVO;
import com.soft.sys.model.vo.RegionVO;
import com.soft.sys.service.SysRegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 针对表【sys_region】的数据库操作Service实现
 *
 * @author cyx
 * @date 2026-12-18
 */
@Service
@RequiredArgsConstructor
public class SysRegionServiceImpl extends ServiceImpl<SysRegionMapper, SysRegion>
        implements SysRegionService {

    /**
     * 行政区划代码：6 位（省/市/县）+ 可选 3 位乡镇 + 可选 3 位村社区
     */
    private static final Pattern CODE_PATTERN = Pattern.compile("^\\d{6}(\\d{3}){0,2}$");

    /**
     * 最多支持到村社区（第 5 级）
     */
    private static final int MAX_LEVEL = 5;

    /**
     * 导入时单次 IN 查询的分片大小
     */
    private static final int IN_BATCH_SIZE = 500;

    private static final int DEFAULT_TREE_MAX_LEVEL = 3;

    private static final int IMPORT_ERROR_LIMIT = 100;

    private final SysRegionMapper sysRegionMapper;

    @Override
    public List<RegionTreeVO> getRegionTree(Long parentId, Integer maxLevel) {
        int limit = maxLevel == null ? DEFAULT_TREE_MAX_LEVEL : maxLevel;
        if (limit < 1) {
            limit = 1;
        }
        if (limit > MAX_LEVEL) {
            limit = MAX_LEVEL;
        }

        List<RegionTreeVO> all = sysRegionMapper.getRegionList(limit);
        Map<String, RegionTreeVO> map = new LinkedHashMap<>();
        for (RegionTreeVO node : all) {
            map.put(node.getId(), node);
        }

        List<RegionTreeVO> roots = new ArrayList<>();
        for (RegionTreeVO node : all) {
            if (node.getParentId() == null || !map.containsKey(node.getParentId())) {
                roots.add(node);
            } else {
                map.get(node.getParentId()).getChildren().add(node);
            }
        }

        if (parentId == null) {
            return roots;
        }
        RegionTreeVO target = map.get(String.valueOf(parentId));
        return target == null ? List.of() : List.of(target);
    }

    @Override
    public List<RegionTreeVO> getChildren(Long parentId) {
        List<RegionTreeVO> children = sysRegionMapper.getChildren(parentId);
        children.forEach(child -> child.setChildren(null));
        return children;
    }

    @Override
    public PageVO<RegionVO> getRegions(GetRegionsDTO request) {
        IPage<RegionVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = sysRegionMapper.getRegions(page, request);
        PageVO<RegionVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public RegionVO getRegion(Long id) {
        RegionVO region = sysRegionMapper.getRegion(id);
        if (region == null) {
            throw new GlobalException("行政区划不存在");
        }
        return region;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRegion(SaveRegionDTO request) {
        String code = request.getCode().trim();
        String name = request.getName().trim();
        checkCodeUnique(code, null);

        int level = 1;
        if (request.getParentId() != null) {
            SysRegion parent = sysRegionMapper.selectById(request.getParentId());
            if (parent == null) {
                throw new GlobalException("上级区划不存在");
            }
            level = (parent.getLevel() == null ? 1 : parent.getLevel()) + 1;
            if (level > MAX_LEVEL) {
                throw new GlobalException("行政区划最多支持 " + MAX_LEVEL + " 级");
            }
        }
        validateCoordinate(request.getLongitude(), request.getLatitude());
        validateStatus(request.getStatus());

        SysRegion entity = new SysRegion();
        entity.setParentId(request.getParentId());
        entity.setCode(code);
        entity.setName(name);
        entity.setShortName(trimToNull(request.getShortName()));
        entity.setLevel(level);
        entity.setLongitude(request.getLongitude());
        entity.setLatitude(request.getLatitude());
        entity.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        entity.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        entity.setRemark(trimToNull(request.getRemark()));
        sysRegionMapper.insert(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editRegion(EditRegionDTO request) {
        SysRegion existing = sysRegionMapper.selectById(request.getId());
        if (existing == null) {
            throw new GlobalException("行政区划不存在");
        }
        String code = request.getCode().trim();
        String name = request.getName().trim();
        checkCodeUnique(code, request.getId());
        validateCoordinate(request.getLongitude(), request.getLatitude());
        validateStatus(request.getStatus());

        int oldLevel = existing.getLevel() == null ? 1 : existing.getLevel();
        int newLevel = 1;
        Long parentId = request.getParentId();
        List<Long> selfAndDescendants = TreeCascadeUtil.collectSelfAndDescendantIds(
                List.of(request.getId()), sysRegionMapper::getChildRegionIds);
        if (parentId != null) {
            if (parentId.equals(request.getId())) {
                throw new GlobalException("上级区划不能选择自己");
            }
            SysRegion parent = sysRegionMapper.selectById(parentId);
            if (parent == null) {
                throw new GlobalException("上级区划不存在");
            }
            if (selfAndDescendants.contains(parentId)) {
                throw new GlobalException("上级区划不能选择自己的下级");
            }
            newLevel = (parent.getLevel() == null ? 1 : parent.getLevel()) + 1;
            if (newLevel > MAX_LEVEL) {
                throw new GlobalException("行政区划最多支持 " + MAX_LEVEL + " 级");
            }
        }

        // 调整上级导致层级变化时，整棵子树层级同步平移，并保证最深节点不超过最大层级
        int offset = newLevel - oldLevel;
        if (offset != 0) {
            List<Long> descendants = new ArrayList<>(selfAndDescendants);
            descendants.remove(request.getId());
            if (!descendants.isEmpty()) {
                Integer maxDescendantLevel = sysRegionMapper.getMaxLevel(descendants);
                if (maxDescendantLevel != null && maxDescendantLevel + offset > MAX_LEVEL) {
                    throw new GlobalException("调整上级后，下级区划层级将超过 " + MAX_LEVEL + " 级");
                }
                sysRegionMapper.updateLevelOffset(descendants, offset);
            }
        }

        SysRegion entity = new SysRegion();
        entity.setId(request.getId());
        entity.setParentId(parentId);
        entity.setCode(code);
        entity.setName(name);
        entity.setShortName(trimToNull(request.getShortName()));
        entity.setLevel(newLevel);
        entity.setLongitude(request.getLongitude());
        entity.setLatitude(request.getLatitude());
        entity.setSortOrder(request.getSortOrder());
        entity.setStatus(request.getStatus());
        entity.setRemark(trimToNull(request.getRemark()));
        sysRegionMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRegion(Long id) {
        SysRegion existing = sysRegionMapper.selectById(id);
        if (existing == null) {
            throw new GlobalException("行政区划不存在");
        }
        // 级联删除自身 + 全部下级区划
        List<Long> ids = TreeCascadeUtil.collectSelfAndDescendantIds(List.of(id), sysRegionMapper::getChildRegionIds);
        sysRegionMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegionImportResultVO importRegions(List<ImportRegionDTO> list) {
        if (list == null || list.isEmpty()) {
            throw new GlobalException("导入数据为空");
        }
        RegionImportResultVO result = new RegionImportResultVO();
        result.setTotal(list.size());
        List<String> errors = new ArrayList<>();

        // 1. 单条校验 + 同编码去重（后者覆盖前者），校验失败的记录跳过不影响其余数据
        Map<String, ImportRegionDTO> dedup = new LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            ImportRegionDTO item = list.get(i);
            int line = i + 1;
            if (item == null) {
                errors.add("第 " + line + " 条：数据为空");
                continue;
            }
            String code = trimToNull(item.getCode());
            String name = trimToNull(item.getName());
            if (code == null || !CODE_PATTERN.matcher(code).matches()) {
                errors.add("第 " + line + " 条：区划编码「" + item.getCode() + "」格式错误，须为 6、9 或 12 位数字");
                continue;
            }
            if (name == null) {
                errors.add("第 " + line + " 条（编码 " + code + "）：区划名称不能为空");
                continue;
            }
            if (name.length() > 64) {
                errors.add("第 " + line + " 条（编码 " + code + "）：区划名称不能超过 64 个字符");
                continue;
            }
            String shortName = trimToNull(item.getShortName());
            if (shortName != null && shortName.length() > 32) {
                errors.add("第 " + line + " 条（编码 " + code + "）：简称不能超过 32 个字符");
                continue;
            }
            String remark = trimToNull(item.getRemark());
            if (remark != null && remark.length() > 255) {
                errors.add("第 " + line + " 条（编码 " + code + "）：备注不能超过 255 个字符");
                continue;
            }
            try {
                validateCoordinate(item.getLongitude(), item.getLatitude());
                validateStatus(item.getStatus());
            } catch (GlobalException e) {
                errors.add("第 " + line + " 条（编码 " + code + "）：" + e.getMessage());
                continue;
            }
            item.setCode(code);
            item.setName(name);
            item.setShortName(shortName);
            item.setRemark(remark);
            item.setParentCode(trimToNull(item.getParentCode()));
            dedup.put(code, item);
        }

        // 2. 父级先于子级处理：按编码长度升序，再按编码字典序
        List<ImportRegionDTO> sorted = new ArrayList<>(dedup.values());
        sorted.sort(Comparator.comparingInt((ImportRegionDTO d) -> d.getCode().length())
                .thenComparing(ImportRegionDTO::getCode));

        // 3. 预加载本批涉及的全部编码（含推断出的上级编码）在库中的记录
        Set<String> queryCodes = new HashSet<>();
        for (ImportRegionDTO dto : sorted) {
            queryCodes.add(dto.getCode());
            if (dto.getParentCode() != null) {
                queryCodes.add(dto.getParentCode());
            } else {
                String inferred = inferParentCode(dto.getCode());
                if (inferred != null) {
                    queryCodes.add(inferred);
                }
            }
        }
        Map<String, SysRegion> existingMap = loadExistingByCodes(queryCodes);
        Map<String, Long> codeIdMap = new HashMap<>();
        Map<String, Integer> codeLevelMap = new HashMap<>();
        for (SysRegion region : existingMap.values()) {
            codeIdMap.put(region.getCode(), region.getId());
            codeLevelMap.put(region.getCode(), region.getLevel() == null ? 1 : region.getLevel());
        }
        Set<String> existingCodes = existingMap.keySet();

        List<SysRegion> inserts = new ArrayList<>();
        List<SysRegion> updates = new ArrayList<>();

        for (ImportRegionDTO dto : sorted) {
            String code = dto.getCode();
            String parentCode = dto.getParentCode();
            if (parentCode == null) {
                parentCode = inferParentCode(code);
            }
            int level = 1;
            if (parentCode != null) {
                Integer parentLevel = codeLevelMap.get(parentCode);
                if (parentLevel == null || !codeIdMap.containsKey(parentCode)) {
                    errors.add("编码 " + code + "：上级区划编码 " + parentCode + " 不存在，请先导入上级区划");
                    continue;
                }
                level = parentLevel + 1;
            }
            if (level > MAX_LEVEL) {
                errors.add("编码 " + code + "：层级超过 " + MAX_LEVEL + " 级");
                continue;
            }
            Long parentId = parentCode == null ? null : codeIdMap.get(parentCode);

            SysRegion entity = new SysRegion();
            entity.setParentId(parentId);
            entity.setCode(code);
            entity.setName(dto.getName());
            entity.setShortName(dto.getShortName());
            entity.setLevel(level);
            entity.setLongitude(dto.getLongitude());
            entity.setLatitude(dto.getLatitude());
            entity.setSortOrder(dto.getSortOrder());
            entity.setRemark(dto.getRemark());

            if (existingCodes.contains(code)) {
                entity.setId(codeIdMap.get(code));
                entity.setStatus(dto.getStatus());
                updates.add(entity);
            } else {
                // 预先分配主键，保证子级解析 parentId 时父级已有 id
                Long id = IdWorker.getId();
                entity.setId(id);
                entity.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
                entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
                inserts.add(entity);
                codeIdMap.put(code, id);
            }
            codeLevelMap.put(code, level);
        }

        if (!inserts.isEmpty()) {
            this.saveBatch(inserts, IN_BATCH_SIZE);
        }
        if (!updates.isEmpty()) {
            this.updateBatchById(updates, IN_BATCH_SIZE);
        }

        result.setInserted(inserts.size());
        result.setUpdated(updates.size());
        result.setFailed(errors.size());
        if (!errors.isEmpty()) {
            result.setErrors(errors.size() > IMPORT_ERROR_LIMIT
                    ? new ArrayList<>(errors.subList(0, IMPORT_ERROR_LIMIT))
                    : errors);
        }
        return result;
    }

    /**
     * 按编码规则推断上级编码：6 位省/市/县，9 位乡镇（上级取前 6 位），12 位村社区（上级取前 9 位）
     */
    private String inferParentCode(String code) {
        if (code.length() == 6) {
            if (code.endsWith("0000")) {
                return null;
            }
            if (code.endsWith("00")) {
                return code.substring(0, 2) + "0000";
            }
            return code.substring(0, 4) + "00";
        }
        if (code.length() == 9) {
            return code.substring(0, 6);
        }
        if (code.length() == 12) {
            return code.substring(0, 9);
        }
        return null;
    }

    private Map<String, SysRegion> loadExistingByCodes(Collection<String> codes) {
        Map<String, SysRegion> map = new HashMap<>();
        List<String> all = new ArrayList<>(codes);
        for (int i = 0; i < all.size(); i += IN_BATCH_SIZE) {
            List<String> batch = all.subList(i, Math.min(i + IN_BATCH_SIZE, all.size()));
            List<SysRegion> regions = this.list(Wrappers.lambdaQuery(SysRegion.class)
                    .select(SysRegion::getId, SysRegion::getCode, SysRegion::getLevel)
                    .in(SysRegion::getCode, batch));
            for (SysRegion region : regions) {
                map.put(region.getCode(), region);
            }
        }
        return map;
    }

    private void checkCodeUnique(String code, Long excludeId) {
        Long count = sysRegionMapper.selectCount(Wrappers.lambdaQuery(SysRegion.class)
                .eq(SysRegion::getCode, code)
                .ne(excludeId != null, SysRegion::getId, excludeId));
        if (count != null && count > 0) {
            throw new GlobalException("区划编码「" + code + "」已存在");
        }
    }

    private void validateCoordinate(BigDecimal longitude, BigDecimal latitude) {
        if (longitude != null
                && (longitude.compareTo(BigDecimal.valueOf(-180)) < 0 || longitude.compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw new GlobalException("经度取值范围为 -180 ~ 180");
        }
        if (latitude != null
                && (latitude.compareTo(BigDecimal.valueOf(-90)) < 0 || latitude.compareTo(BigDecimal.valueOf(90)) > 0)) {
            throw new GlobalException("纬度取值范围为 -90 ~ 90");
        }
    }

    private void validateStatus(Integer status) {
        if (status != null && status != 0 && status != 1) {
            throw new GlobalException("状态只能为 0（停用）或 1（启用）");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
