package com.soft.sys.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.BaseConstant;
import com.soft.common.constants.DictConstant;
import com.soft.sys.entity.SysMenu;
import com.soft.common.exception.GlobalException;
import com.soft.sys.mapper.SysMenuMapper;
import com.soft.common.model.ctf.MenuTree;
import com.soft.sys.model.request.EditMenuDTO;
import com.soft.sys.model.request.GetMenuListDTO;
import com.soft.sys.model.request.PageMenuTreeDTO;
import com.soft.sys.model.request.SaveMenuDTO;
import com.soft.sys.model.vo.*;
import com.soft.sys.service.SysDictDataService;
import com.soft.sys.service.SysMenuService;
import com.soft.security.util.SecurityUtil;
import com.soft.common.utils.TreeCascadeUtil;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
* @author cyq
* @description 针对表【sys_menu(菜单信息表)】的数据库操作Service实现
* @createDate 2024-11-16 11:23:42
*/
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu>
    implements SysMenuService{

    private final SysMenuMapper sysMenuMapper;

    private final SysDictDataService sysDictDataService;

    @Override
    public List<GetSelectMenuVO> getSelectMenu(String type) {
        Set<String> parentTypes = resolveSelectableParentTypes(type);
        List<GetSelectMenuVO> all = sysMenuMapper.getSelectMenu(List.of(
                BaseConstant.MENU_TYPE_MODULE, BaseConstant.MENU_TYPE_DIRECTORY, BaseConstant.MENU_TYPE_MENU));
        if (CollectionUtil.isEmpty(all)) {
            return Collections.emptyList();
        }

        Map<String, GetSelectMenuVO> nodeMap = new HashMap<>();
        for (GetSelectMenuVO node : all) {
            if ("".equals(node.getParentId())) {
                node.setParentId(null);
            }
            // 仅允许父级类型的节点被选中，其余节点只用于展开下级路径
            node.setDisabled(!parentTypes.contains(node.getType()));
            nodeMap.put(node.getId(), node);
        }

        // 只保留自身或后代可作为父级的节点，以及这些节点的祖先链
        Set<String> keepIds = new HashSet<>();
        for (GetSelectMenuVO node : all) {
            if (Boolean.FALSE.equals(node.getDisabled())) {
                GetSelectMenuVO current = node;
                while (current != null && keepIds.add(current.getId())) {
                    current = nodeMap.get(current.getParentId());
                }
            }
        }
        List<GetSelectMenuVO> kept = all.stream()
                .filter(node -> keepIds.contains(node.getId()))
                .toList();
        List<GetSelectMenuVO> tree = buildTree(kept);
        sortSelectMenuTree(tree);
        return tree;
    }

    /**
     * 按当前菜单类型解析允许作为父级的菜单类型
     */
    private Set<String> resolveSelectableParentTypes(String type) {
        switch (type) {
            case BaseConstant.MENU_TYPE_DIRECTORY:
                return Set.of(BaseConstant.MENU_TYPE_MODULE);
            case BaseConstant.MENU_TYPE_MENU:
                return Set.of(BaseConstant.MENU_TYPE_MODULE, BaseConstant.MENU_TYPE_DIRECTORY);
            case BaseConstant.MENU_TYPE_BUTTON:
                return Set.of(BaseConstant.MENU_TYPE_MENU);
            default:
                throw new GlobalException("未知的菜单类型");
        }
    }

    /**
     * 递归按 sortOrder 升序排列父级级联树
     */
    private void sortSelectMenuTree(List<GetSelectMenuVO> nodes) {
        if (CollectionUtil.isEmpty(nodes)) {
            return;
        }
        nodes.sort(Comparator.comparing(GetSelectMenuVO::getSortOrder,
                Comparator.nullsLast(Integer::compareTo)));
        for (GetSelectMenuVO node : nodes) {
            sortSelectMenuTree(node.getChildren());
        }
    }

    @Override
    public void saveMenu(SaveMenuDTO request) {
        checkMenuType(request.getType());
        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(request, sysMenu);
        sysMenuMapper.insert(sysMenu);
    }

    @Override
    public void editMenu(EditMenuDTO request) {
        checkMenuType(request.getType());
        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(request, sysMenu);
        sysMenuMapper.updateById(sysMenu);
    }

    /**
     * 校验菜单类型是否在字典 menu_type 的启用项中
     */
    private void checkMenuType(String type) {
        Map<String, String> menuTypeDict = sysDictDataService.getDictDataMap(DictConstant.MENU_TYPE);
        if (menuTypeDict == null || !menuTypeDict.containsKey(type)) {
            throw new GlobalException("菜单类型不在字典 " + DictConstant.MENU_TYPE + " 的启用项中");
        }
    }

    @Override
    public PageVO<GetMenuListVO> getMenuList(GetMenuListDTO request) {
        IPage<GetMenuListVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        sysMenuMapper.getMenuList(page, request);
        PageVO<GetMenuListVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public GetMenuVO getMenu(Long id) {
        return sysMenuMapper.getMenu(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMenu(Long id) {
        // 级联收集自身 + 所有子菜单
        List<Long> ids = TreeCascadeUtil.collectSelfAndDescendantIds(List.of(id), sysMenuMapper::getByIds);

        // 物理删除后关联表不会自动清理，先解除角色与这些菜单的绑定关系
        sysMenuMapper.deleteRoleMenusByMenuIds(ids);

        sysMenuMapper.deleteByIds(ids);
    }

    @Override
    public void enableMenu(Long id) {
        sysMenuMapper.enableMenu(id);
    }

    @Override
    public void disableMenu(Long id) {
        sysMenuMapper.disableMenu(id);
    }

    @Override
    public List<MenusVO> getMenuRoute() {
        Long userId = SecurityUtil.getUserInfo().getId();
        if (userId == null) {
            return new ArrayList<>();
        }
        List<MenusVO> menus = sysMenuMapper.getMenuRoute(userId);
        return getMenusVos(menus);
    }

    @Override
    public List<GetMenuTreeVO> getMenuTree() {
        List<GetMenuTreeVO> menuTreeVos = sysMenuMapper.getMenuTree();
        if (CollectionUtil.isNotEmpty(menuTreeVos)) {
            return buildTree(menuTreeVos);
        }
        return menuTreeVos;
    }

    @Override
    public List<GetAssignedMenuVO> getAssignedMenu(Long roleId) {
        return sysMenuMapper.getAssignedMenu(roleId);
    }

    @Override
    public void menuShow(Long id) {
        sysMenuMapper.menuShow(id);
    }

    @Override
    public void menuHide(Long id) {
        sysMenuMapper.menuHide(id);
    }

    @Override
    public List<MenusVO> getLeftMenus() {
        Long userId = SecurityUtil.getUserInfo().getId();
        if (userId == null) {
            return new ArrayList<>();
        }
        List<MenusVO> menus = sysMenuMapper.getLeftMenus(userId);
        return getMenusVos(menus);
    }

    @Override
    public PageVO<PageMenuTreeVO> pageMenuTree(PageMenuTreeDTO request) {
        IPage<PageMenuTreeVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = sysMenuMapper.pageMenuTree(page, request);
        return PageVO.<PageMenuTreeVO>builder().records(page.getRecords()).total(page.getTotal()).build();
    }

    /**
     * 获取菜单树结构数据
     *
     * @param menus 菜单列表数据
     * @return 处理后的菜单树结构，如果输入为空则返回原列表，否则返回构建好的树形结构
     */
    @Nullable
    private List<MenusVO> getMenusVos(List<MenusVO> menus) {
        if (CollectionUtil.isNotEmpty(menus)) {
            menus = buildTree(menus);
            // 移除没有子菜单的一级菜单项；模块类型作为顶部入口允许无子菜单
            for (int i = 0; i < menus.size();) {
                MenusVO menusVo = menus.get(i);
                if (!BaseConstant.MENU_TYPE_MODULE.equals(menusVo.getType())
                        && CollectionUtil.isEmpty(menusVo.getChildren())) {
                    menus.remove(i);
                } else {
                    i++;
                }
            }
        }

        sortMenuTree(menus);
        return menus;
    }

    /**
     * 递归按 sortOrder 升序排列菜单树的所有层级
     */
    private void sortMenuTree(List<MenusVO> menus) {
        if (CollectionUtil.isEmpty(menus)) {
            return;
        }
        menus.sort(Comparator.comparing(MenusVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)));
        for (MenusVO menu : menus) {
            sortMenuTree(menu.getChildren());
        }
    }

    /**
     * 菜单结构树
     * @param menusVos
     * @return
     */
    private <T extends MenuTree<T>> List<T> buildTree(List<T> menusVos) {

        Map<String, T> map = new HashMap<>();
        List<T> tree = new ArrayList<>();

        // 将菜单存入映射
        for (T menu : menusVos) {
            map.put(menu.getId(), menu);
        }

        // 构建树结构
        for (T menu : menusVos) {
            if (menu.getParentId() == null) {
                tree.add(menu);
            } else {
                T parent = map.get(menu.getParentId());
                if (parent != null) {
                    parent.getChildren().add(menu);
                }
            }
        }

        return tree;
    }
}




