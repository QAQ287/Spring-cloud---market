-- ============================================================
-- 运营端 RBAC 权限体系初始化
-- 方案：AAA（角色级 + 菜单按权限渲染 + 保留 user_type 粗过滤）
--       同时建权限点数据为后续升级 B 方案铺路
-- 内容：
--   1. 清理测试残留的 merchant 角色
--   2. 补充 t_sys_permission 表（如果不存在）
--   3. 补充 t_sys_role_permission / t_sys_user_role 表（如果不存在）
--   4. 初始化 4 个运营端角色
--   5. 初始化权限点（按运营端模块组织）
--   6. 初始化角色-权限关联（super_admin 全权限，其他按职责）
-- ============================================================

USE maket_admin;

-- ============================================================
-- 1. 清理测试残留的 merchant 角色（运营端不需要此角色）
-- ============================================================
UPDATE t_sys_role SET deleted = 1 WHERE role_key = 'merchant' AND deleted = 0;

-- ============================================================
-- 2. 权限点表（如果不存在则创建）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_permission (
    id BIGINT PRIMARY KEY,
    parent_id BIGINT DEFAULT 0 COMMENT '父权限ID',
    permission_name VARCHAR(100) NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100) NOT NULL COMMENT '权限码，如 user:list',
    type INT DEFAULT 1 COMMENT '1菜单 2按钮',
    sort INT DEFAULT 0,
    status INT DEFAULT 1 COMMENT '0禁用 1正常',
    remark VARCHAR(500),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
) COMMENT='RBAC 权限点';

-- ============================================================
-- 3. 角色-权限关联表（如果不存在则创建）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_role_permission (
    id BIGINT PRIMARY KEY,
    role_id BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
) COMMENT='RBAC 角色-权限关联';

-- ============================================================
-- 4. 用户-角色关联表（如果不存在则创建）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_user_role (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    create_by VARCHAR(100),
    update_by VARCHAR(100),
    deleted INT DEFAULT 0
) COMMENT='RBAC 用户-角色关联';

-- ============================================================
-- 5. 初始化 4 个运营端角色
--    ID 从 100 开始，避开测试种子数据（1=Super Admin/2=Operator/3=Merchant）
--    注意：现有 t_sys_role 表无 role_code 字段，仅用 role_key
-- ============================================================
INSERT IGNORE INTO t_sys_role (id, role_name, role_key, sort, status, remark, create_time, update_time, deleted) VALUES
    (100, '超级管理员', 'super_admin', 1, 1, '运营平台超级管理员，拥有全部权限', NOW(), NOW(), 0),
    (101, '运营专员',   'operator',    2, 1, '负责商品/店铺审核、营销活动',     NOW(), NOW(), 0),
    (102, '风控专员',   'risk_officer',3, 1, '负责内容审核、违规处理',           NOW(), NOW(), 0),
    (103, '客服主管',   'cs_admin',    4, 1, '负责用户咨询、订单售后介入',       NOW(), NOW(), 0);

-- ============================================================
-- 6. 初始化权限点（按运营端模块组织）
--    ID 从 1000 开始，分模块编号：
--      1xxx 系统管理  2xxx 用户管理  3xxx 商家管理
--      4xxx 风控      5xxx 活动运营  6xxx 数据分析  7xxx 数据大盘
-- ============================================================
INSERT IGNORE INTO t_sys_permission (id, parent_id, permission_name, permission_code, type, sort, status, remark, create_time, update_time, deleted) VALUES
    -- 7xxx 数据大盘
    (7000, 0,    '数据大盘', 'dashboard:view', 1, 1, 1, '查看运营大盘', NOW(), NOW(), 0),

    -- 1xxx 系统管理
    (1000, 0,    '系统管理', 'system:*',       1, 10, 1, '系统管理目录', NOW(), NOW(), 0),
    (1001, 1000, '角色管理', 'system:role:list',   1, 1, 1, '查看角色列表', NOW(), NOW(), 0),
    (1002, 1000, '角色管理', 'system:role:edit',   2, 2, 1, '新增/编辑/删除角色', NOW(), NOW(), 0),
    (1003, 1000, '角色管理', 'system:role:perm',   2, 3, 1, '分配角色权限', NOW(), NOW(), 0),
    (1004, 1000, '菜单管理', 'system:menu:list',   1, 4, 1, '查看菜单列表', NOW(), NOW(), 0),
    (1005, 1000, '菜单管理', 'system:menu:edit',   2, 5, 1, '新增/编辑/删除菜单', NOW(), NOW(), 0),
    (1006, 1000, '配置中心', 'system:config:list', 1, 6, 1, '查看系统配置', NOW(), NOW(), 0),
    (1007, 1000, '配置中心', 'system:config:edit', 2, 7, 1, '编辑系统配置', NOW(), NOW(), 0),
    (1008, 1000, '字典管理', 'system:dict:list',   1, 8, 1, '查看字典', NOW(), NOW(), 0),
    (1009, 1000, '字典管理', 'system:dict:edit',   2, 9, 1, '编辑字典', NOW(), NOW(), 0),
    (1010, 1000, '公告管理', 'system:notice:list', 1, 10, 1, '查看公告', NOW(), NOW(), 0),
    (1011, 1000, '公告管理', 'system:notice:edit', 2, 11, 1, '编辑公告', NOW(), NOW(), 0),
    (1012, 1000, '弹窗管理', 'system:popup:list',  1, 12, 1, '查看弹窗', NOW(), NOW(), 0),
    (1013, 1000, '弹窗管理', 'system:popup:edit',  2, 13, 1, '编辑弹窗', NOW(), NOW(), 0),
    (1014, 1000, '渠道配置', 'system:channel:list',1, 14, 1, '查看渠道', NOW(), NOW(), 0),
    (1015, 1000, '渠道配置', 'system:channel:edit',2, 15, 1, '编辑渠道', NOW(), NOW(), 0),
    (1016, 1000, '员工管理', 'system:staff:list',  1, 16, 1, '查看员工', NOW(), NOW(), 0),
    (1017, 1000, '员工管理', 'system:staff:edit',  2, 17, 1, '新增/编辑员工', NOW(), NOW(), 0),
    (1018, 1000, '员工管理', 'system:staff:role',  2, 18, 1, '给员工分配角色', NOW(), NOW(), 0),

    -- 2xxx 用户管理
    (2000, 0,    '用户管理', 'user:list',   1, 20, 1, '查看用户列表', NOW(), NOW(), 0),
    (2001, 2000, '用户管理', 'user:edit',   2, 21, 1, '编辑用户信息', NOW(), NOW(), 0),
    (2002, 2000, '用户管理', 'user:disable',2, 22, 1, '禁用/启用用户', NOW(), NOW(), 0),

    -- 3xxx 商家管理
    (3000, 0,    '商家管理', 'store:list',   1, 30, 1, '查看商家列表', NOW(), NOW(), 0),
    (3001, 3000, '商家管理', 'store:audit',  2, 31, 1, '审核商家入驻', NOW(), NOW(), 0),
    (3002, 3000, '商家管理', 'store:disable',2, 32, 1, '禁用/启用商家', NOW(), NOW(), 0),

    -- 4xxx 风控
    (4000, 0,    '权限&风控', 'risk:*',           1, 40, 1, '风控目录', NOW(), NOW(), 0),
    (4001, 4000, '内容审核', 'risk:content:audit',2, 41, 1, '内容审核操作', NOW(), NOW(), 0),
    (4002, 4000, '违规处罚', 'risk:violation:list',1, 42, 1, '查看违规列表', NOW(), NOW(), 0),
    (4003, 4000, '违规处罚', 'risk:violation:handle',2, 43, 1, '处理违规', NOW(), NOW(), 0),

    -- 5xxx 活动运营
    (5000, 0,    '活动运营', 'marketing:*',           1, 50, 1, '活动运营目录', NOW(), NOW(), 0),
    (5001, 5000, '活动管理', 'marketing:activity:list',1, 51, 1, '查看活动列表', NOW(), NOW(), 0),
    (5002, 5000, '活动管理', 'marketing:activity:edit',2, 52, 1, '新增/编辑活动', NOW(), NOW(), 0),
    (5003, 5000, '营销效果', 'marketing:effect:view',  1, 53, 1, '查看营销效果', NOW(), NOW(), 0),

    -- 6xxx 数据分析
    (6000, 0,    '数据分析', 'data:*',             1, 60, 1, '数据分析目录', NOW(), NOW(), 0),
    (6001, 6000, '用户画像', 'data:portrait:view', 1, 61, 1, '查看用户画像', NOW(), NOW(), 0),
    (6002, 6000, '流量分析', 'data:traffic:view',  1, 62, 1, '查看流量分析', NOW(), NOW(), 0);

-- ============================================================
-- 7. 初始化角色-权限关联
--    super_admin: 全部权限
--    operator:    商品/商家审核 + 活动 + 数据大盘
--    risk_officer:风控全部
--    cs_admin:    用户 + 数据大盘
-- ============================================================

-- 7.1 super_admin 拥有全部权限（取所有权限点ID）
INSERT IGNORE INTO t_sys_role_permission (id, role_id, permission_id, create_time, update_time, deleted)
SELECT 100000 + p.id, 100, p.id, NOW(), NOW(), 0
FROM t_sys_permission p WHERE p.deleted = 0;

-- 7.2 operator: 数据大盘 + 商家审核 + 活动运营
INSERT IGNORE INTO t_sys_role_permission (id, role_id, permission_id, create_time, update_time, deleted) VALUES
    (101000, 101, 7000, NOW(), NOW(), 0),  -- dashboard:view
    (101001, 101, 3000, NOW(), NOW(), 0),  -- store:list
    (101002, 101, 3001, NOW(), NOW(), 0),  -- store:audit
    (101003, 101, 5000, NOW(), NOW(), 0),  -- marketing:*
    (101004, 101, 5001, NOW(), NOW(), 0),  -- marketing:activity:list
    (101005, 101, 5002, NOW(), NOW(), 0),  -- marketing:activity:edit
    (101006, 101, 5003, NOW(), NOW(), 0),  -- marketing:effect:view
    (101007, 101, 6000, NOW(), NOW(), 0),  -- data:*
    (101008, 101, 6001, NOW(), NOW(), 0),  -- data:portrait:view
    (101009, 101, 6002, NOW(), NOW(), 0);  -- data:traffic:view

-- 7.3 risk_officer: 风控全部 + 数据大盘
INSERT IGNORE INTO t_sys_role_permission (id, role_id, permission_id, create_time, update_time, deleted) VALUES
    (102000, 102, 7000, NOW(), NOW(), 0),  -- dashboard:view
    (102001, 102, 4000, NOW(), NOW(), 0),  -- risk:*
    (102002, 102, 4001, NOW(), NOW(), 0),  -- risk:content:audit
    (102003, 102, 4002, NOW(), NOW(), 0),  -- risk:violation:list
    (102004, 102, 4003, NOW(), NOW(), 0);  -- risk:violation:handle

-- 7.4 cs_admin: 用户管理 + 数据大盘
INSERT IGNORE INTO t_sys_role_permission (id, role_id, permission_id, create_time, update_time, deleted) VALUES
    (103000, 103, 7000, NOW(), NOW(), 0),  -- dashboard:view
    (103001, 103, 2000, NOW(), NOW(), 0),  -- user:list
    (103002, 103, 2001, NOW(), NOW(), 0),  -- user:edit
    (103003, 103, 2002, NOW(), NOW(), 0);  -- user:disable

-- ============================================================
-- 8. 旧测试种子数据清理（保留 admin/operator 历史角色，仅删 merchant）
--    旧的 ID=1/2 角色保留兼容性，正式使用 100+ 的角色
-- ============================================================
-- 已在步骤 1 完成

-- ============================================================
-- 9. 给现有运营账号分配 super_admin 角色
--    运营账号存在 maket_auth.t_user 表（userType=2）
--    角色关联存在 maket_admin.t_sys_user_role 表
--    这里用子查询把所有运营账号都分配 super_admin（roleId=100）
--    生产环境应该按实际职责分配，这里仅作初始化兜底
-- ============================================================
USE maket_admin;

-- 如果 maket_auth 和 maket_admin 在同一 MySQL 实例，可以用跨库查询
INSERT IGNORE INTO t_sys_user_role (id, user_id, role_id, create_time, update_time, deleted)
SELECT 200000 + u.id, u.id, 100, NOW(), NOW(), 0
FROM maket_auth.t_user u
WHERE u.user_type = 2 AND u.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM t_sys_user_role ur
      WHERE ur.user_id = u.id AND ur.deleted = 0
  );

-- ============================================================
-- 完成。验证：
--   SELECT * FROM t_sys_role WHERE deleted = 0;
--   SELECT * FROM t_sys_permission WHERE deleted = 0;
--   SELECT r.role_key, p.permission_code
--   FROM t_sys_role_permission rp
--   JOIN t_sys_role r ON r.id = rp.role_id
--   JOIN t_sys_permission p ON p.id = rp.permission_id
--   WHERE rp.deleted = 0 ORDER BY r.id, p.id;
--   SELECT ur.user_id, r.role_key FROM t_sys_user_role ur
--   JOIN t_sys_role r ON r.id = ur.role_id WHERE ur.deleted = 0;
-- ============================================================
