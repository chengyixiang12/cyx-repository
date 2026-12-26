-- 菜单类型改用字典 menu_type（value：1-模块，2-目录，3-菜单，4-按钮）
-- 说明：旧编码 0-目录、1-菜单、2-按钮 与新编码数字重叠，必须用单条 CASE 一次完成映射，避免二次转换
ALTER TABLE `sys_menu`
    MODIFY COLUMN `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '菜单类型：对应字典 menu_type（1-模块，2-目录，3-菜单，4-按钮）';

UPDATE `sys_menu`
SET `type` = CASE `type`
                 WHEN '0' THEN '2'
                 WHEN '1' THEN '3'
                 WHEN '2' THEN '4'
                 WHEN 'module' THEN '1'
                 WHEN 'directory' THEN '2'
                 WHEN 'menu' THEN '3'
                 WHEN 'button' THEN '4'
                 ELSE `type`
                 END
WHERE `type` IN ('0', '1', '2', 'module', 'directory', 'menu', 'button');

-- 字典类型与字典项：INSERT IGNORE 保证已有 menu_type 字典时幂等，不覆盖线上启停配置
INSERT IGNORE INTO `sys_dict_type` (`id`, `sort_order`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `dict_name`, `dict_type`, `status`, `remark`)
VALUES (2130000000000000001, NULL, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '菜单类型', 'menu_type', 1, '菜单模块类型取值');

INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type_id`, `sort_order`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `label`, `value`, `css_class`, `list_class`, `is_default`, `status`, `remark`)
VALUES (2130000000000000011, 2130000000000000001, 1, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '模块', '1', '', '', 0, 0, ''),
       (2130000000000000012, 2130000000000000001, 2, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '目录', '2', '', '', 0, 1, ''),
       (2130000000000000013, 2130000000000000001, 3, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '菜单', '3', '', '', 0, 1, ''),
       (2130000000000000014, 2130000000000000001, 4, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '按钮', '4', '', '', 0, 0, '');
