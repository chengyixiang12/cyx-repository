-- 密钥用途类型字典
-- 前端"新增密钥"下拉框与后端生成校验统一从此字典读取，不再依赖硬编码枚举
INSERT INTO sys_dict_type
(id, sort_order, create_by, create_time, update_by, update_time, del_flag, dict_name, dict_type, status, remark)
SELECT 2100000000000000001, NULL, 1984481955388682242, '2026-11-30 17:19:00', 1984481955388682242, '2026-11-30 17:19:00', '0', '密钥用途类型', 'key_type', 1, '密钥用途；控制前端下拉选项与后端生成校验'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'key_type');

INSERT INTO sys_dict_data
(id, dict_type_id, sort_order, create_by, create_time, update_by, update_time, del_flag, label, value, css_class, list_class, is_default, status, remark)
SELECT 2100000000000000002, 2100000000000000001, 1, 1984481955388682242, '2026-11-30 17:19:00', 1984481955388682242, '2026-11-30 17:19:00', '0', '用户密码密钥', '0', '', '', 1, 1, '登录密码加密使用'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_data d
    JOIN sys_dict_type t ON d.dict_type_id = t.id
    WHERE t.dict_type = 'key_type' AND d.value = '0'
);
