-- ============================================================================
-- 企业级 CMS 内容管理系统 (Enterprise CMS) 数据库初始化脚本
-- 数据库: MySQL 8.0 | 字符集: utf8mb4 | 存储引擎: InnoDB
-- 包含: 14 张核心关联表 + 索引 + 外键 + 初始角色/用户/菜单权限/基础配置数据
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `enterprise_cms`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `enterprise_cms`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- 1. sys_user 用户表
-- ============================================================================
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    `password`    VARCHAR(100) NOT NULL COMMENT '加密密码(BCrypt)',
    `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名/昵称',
    `dept_name`   VARCHAR(50)  DEFAULT NULL COMMENT '所属部门',
    `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态(1启用 0禁用)',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除(0正常 1删除)',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- ============================================================================
-- 2. sys_role 角色表
-- ============================================================================
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `role_name`   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    `role_key`    VARCHAR(50)  NOT NULL COMMENT '角色权限标识',
    `remark`      VARCHAR(200) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- ============================================================================
-- 3. sys_menu 菜单权限表
-- ============================================================================
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
    `parent_id`  BIGINT       NOT NULL DEFAULT 0 COMMENT '父菜单ID(0为顶级)',
    `menu_name`  VARCHAR(50)  NOT NULL COMMENT '菜单名称',
    `menu_type`  CHAR(1)      NOT NULL COMMENT '类型(M目录 C菜单 F按钮)',
    `path`       VARCHAR(200) DEFAULT NULL COMMENT '路由地址',
    `perms`      VARCHAR(100) DEFAULT NULL COMMENT '权限标识',
    `sort_order` INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    `is_visible` TINYINT      NOT NULL DEFAULT 1 COMMENT '是否可见(1显示 0隐藏)',
    PRIMARY KEY (`id`),
    KEY `idx_parent_sort` (`parent_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

-- ============================================================================
-- 4. sys_user_role 用户角色关联表
-- ============================================================================
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    PRIMARY KEY (`user_id`, `role_id`),
    KEY `idx_role_id` (`role_id`),
    CONSTRAINT `fk_ur_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_ur_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户和角色关联表';

-- ============================================================================
-- 5. sys_role_menu 角色菜单关联表
-- ============================================================================
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu` (
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `menu_id` BIGINT NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (`role_id`, `menu_id`),
    KEY `idx_menu_id` (`menu_id`),
    CONSTRAINT `fk_rm_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_rm_menu` FOREIGN KEY (`menu_id`) REFERENCES `sys_menu` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色和菜单关联表';

-- ============================================================================
-- 6. sys_oper_log 操作审计日志表
-- ============================================================================
DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `module`      VARCHAR(50)  DEFAULT NULL COMMENT '操作模块',
    `action`      VARCHAR(50)  DEFAULT NULL COMMENT '操作类型/动作',
    `oper_user`   VARCHAR(50)  DEFAULT NULL COMMENT '操作人账号',
    `req_url`     VARCHAR(255) DEFAULT NULL COMMENT '请求URI',
    `req_method`  VARCHAR(10)  DEFAULT NULL COMMENT 'HTTP方法',
    `req_param`   TEXT         DEFAULT NULL COMMENT '脱敏后的请求参数',
    `oper_ip`     VARCHAR(64)  DEFAULT NULL COMMENT '操作IP',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态(1成功 0失败)',
    `error_msg`   VARCHAR(500) DEFAULT NULL COMMENT '异常摘要',
    `cost_time`   BIGINT       DEFAULT 0 COMMENT '耗时(ms)',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_oper_user` (`oper_user`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作审计日志表';

-- ============================================================================
-- 7. cms_category 内容分类表
-- ============================================================================
DROP TABLE IF EXISTS `cms_category`;
CREATE TABLE `cms_category` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `parent_id`   BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类ID(0为顶级)',
    `name`        VARCHAR(100) NOT NULL COMMENT '分类名称',
    `description` VARCHAR(300) DEFAULT NULL COMMENT '分类描述',
    `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '排序号(升序)',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态(1启用 0禁用)',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent_status` (`parent_id`, `status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容分类表';

-- ============================================================================
-- 8. cms_article 文章主表
-- ============================================================================
DROP TABLE IF EXISTS `cms_article`;
CREATE TABLE `cms_article` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文章ID',
    `title`        VARCHAR(150) NOT NULL COMMENT '文章标题',
    `summary`      VARCHAR(500) DEFAULT NULL COMMENT '文章摘要',
    `cover_url`    VARCHAR(255) DEFAULT NULL COMMENT '封面图URL',
    `content`      LONGTEXT     NOT NULL COMMENT '文章正文HTML',
    `category_id`  BIGINT       NOT NULL COMMENT '所属分类ID',
    `tags`         VARCHAR(200) DEFAULT NULL COMMENT '标签(逗号分隔)',
    `author_id`    BIGINT       NOT NULL COMMENT '作者用户ID',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态(0草稿 1待审核 2已发布 3已驳回 4定时待发 5已下架)',
    `is_top`       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶(0否 1是)',
    `publish_time` DATETIME     DEFAULT NULL COMMENT '发布时间/定时发布时间',
    `expire_time`  DATETIME     DEFAULT NULL COMMENT '过期下架时间',
    `view_count`   INT          NOT NULL DEFAULT 0 COMMENT '浏览量',
    `version`      INT          NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `is_deleted`   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除(0正常 1回收站)',
    `create_by`    VARCHAR(50)  DEFAULT NULL COMMENT '创建人',
    `update_by`    VARCHAR(50)  DEFAULT NULL COMMENT '更新人',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_cat_status_del` (`category_id`, `status`, `is_deleted`),
    KEY `idx_status_pub` (`status`, `publish_time`),
    KEY `idx_author_id` (`author_id`),
    KEY `idx_view_count` (`view_count`),
    CONSTRAINT `fk_article_category` FOREIGN KEY (`category_id`) REFERENCES `cms_category` (`id`),
    CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章主表';

-- ============================================================================
-- 9. cms_article_history 文章版本快照表
-- ============================================================================
DROP TABLE IF EXISTS `cms_article_history`;
CREATE TABLE `cms_article_history` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '快照ID',
    `article_id`  BIGINT       NOT NULL COMMENT '文章ID',
    `version_num` INT          NOT NULL COMMENT '快照版本号',
    `title`       VARCHAR(150) NOT NULL COMMENT '标题快照',
    `summary`     VARCHAR(500) DEFAULT NULL COMMENT '摘要快照',
    `cover_url`   VARCHAR(255) DEFAULT NULL COMMENT '封面快照',
    `content`     LONGTEXT     NOT NULL COMMENT '正文快照',
    `remark`      VARCHAR(200) DEFAULT NULL COMMENT '版本说明',
    `create_by`   VARCHAR(50)  DEFAULT NULL COMMENT '操作人',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '快照时间',
    PRIMARY KEY (`id`),
    KEY `idx_article_ver` (`article_id`, `version_num`),
    CONSTRAINT `fk_history_article` FOREIGN KEY (`article_id`) REFERENCES `cms_article` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章历史版本快照表';

-- ============================================================================
-- 10. cms_audit_record 审核记录表
-- ============================================================================
DROP TABLE IF EXISTS `cms_audit_record`;
CREATE TABLE `cms_audit_record` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '审核记录ID',
    `article_id`   BIGINT       NOT NULL COMMENT '文章ID',
    `auditor_id`   BIGINT       NOT NULL COMMENT '审核人ID',
    `audit_result` TINYINT      NOT NULL COMMENT '审核结果(1通过 0驳回)',
    `remark`       VARCHAR(500) DEFAULT NULL COMMENT '审核意见/驳回理由',
    `audit_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
    PRIMARY KEY (`id`),
    KEY `idx_article_time` (`article_id`, `audit_time`),
    KEY `idx_auditor_id` (`auditor_id`),
    CONSTRAINT `fk_audit_article` FOREIGN KEY (`article_id`) REFERENCES `cms_article` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_audit_auditor` FOREIGN KEY (`auditor_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章审核记录表';

-- ============================================================================
-- 11. cms_media 媒资素材表
-- ============================================================================
DROP TABLE IF EXISTS `cms_media`;
CREATE TABLE `cms_media` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '媒资ID',
    `file_name`   VARCHAR(200) NOT NULL COMMENT '原始文件名',
    `file_md5`    VARCHAR(32)  NOT NULL COMMENT '文件MD5(用于秒传去重)',
    `file_url`    VARCHAR(255) NOT NULL COMMENT '访问URL',
    `file_path`   VARCHAR(255) DEFAULT NULL COMMENT '物理存储路径',
    `file_type`   VARCHAR(20)  DEFAULT NULL COMMENT '文件类型(image/pdf/video)',
    `media_group` VARCHAR(50)  NOT NULL DEFAULT '默认分组' COMMENT '素材分组',
    `file_size`   BIGINT       DEFAULT 0 COMMENT '文件大小(字节)',
    `create_by`   VARCHAR(50)  DEFAULT NULL COMMENT '上传人',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`id`),
    KEY `idx_file_md5` (`file_md5`),
    KEY `idx_file_type` (`file_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一媒资素材表';

-- ============================================================================
-- 12. cms_site_config 站点与轮播公告配置表
-- ============================================================================
DROP TABLE IF EXISTS `cms_site_config`;
CREATE TABLE `cms_site_config` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '配置ID',
    `config_key`   VARCHAR(100) NOT NULL COMMENT '配置键',
    `config_value` TEXT         DEFAULT NULL COMMENT '配置值/图片URL/公告内容',
    `type`         VARCHAR(20)  NOT NULL COMMENT '类型(site/banner/notice)',
    `title`        VARCHAR(150) DEFAULT NULL COMMENT '标题(轮播/公告标题)',
    `link_url`     VARCHAR(255) DEFAULT NULL COMMENT '跳转链接',
    `sort_order`   INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态(1启用 0禁用)',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_type_status` (`type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站点配置、轮播图与公告表';

-- ============================================================================
-- 13. cms_comment 评论表
-- ============================================================================
DROP TABLE IF EXISTS `cms_comment`;
CREATE TABLE `cms_comment` (
    `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    `article_id`        BIGINT        NOT NULL COMMENT '文章ID',
    `parent_id`         BIGINT        NOT NULL DEFAULT 0 COMMENT '父评论ID(0为一级评论)',
    `reply_to_nickname` VARCHAR(50)   DEFAULT NULL COMMENT '被回复者昵称',
    `nickname`          VARCHAR(50)   NOT NULL COMMENT '评论者昵称',
    `content`           VARCHAR(1000) NOT NULL COMMENT '评论内容',
    `status`            TINYINT       NOT NULL DEFAULT 1 COMMENT '状态(1正常显示 0隐藏)',
    `create_time`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    PRIMARY KEY (`id`),
    KEY `idx_article_status` (`article_id`, `status`),
    CONSTRAINT `fk_comment_article` FOREIGN KEY (`article_id`) REFERENCES `cms_article` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章评论表';

-- ============================================================================
-- 14. cms_sensitive_word 敏感词库表
-- ============================================================================
DROP TABLE IF EXISTS `cms_sensitive_word`;
CREATE TABLE `cms_sensitive_word` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '敏感词ID',
    `word`         VARCHAR(100) NOT NULL COMMENT '敏感词',
    `replace_char` VARCHAR(20)  NOT NULL DEFAULT '***' COMMENT '替换字符',
    `strategy`     TINYINT      NOT NULL DEFAULT 1 COMMENT '策略(1替换为*** 2直接拦截)',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_word` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='敏感词库表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 初始化基础数据 (Seed Data)
-- 默认测试账号密码统一为: 123456
-- BCrypt 密文 ($2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi 对应 123456 仅作占位，
-- 下方为标准 BCrypt(123456, 10) 生成的有效密文)
-- ============================================================================

-- 1. 初始角色
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `remark`) VALUES
(1, '超级管理员', 'admin',        '拥有系统全部管理与内容权限'),
(2, '主编/审核员', 'chief_editor', '拥有内容审核、分类管理、批量发布下架、媒资、站点与风控权限'),
(3, '内容编辑',   'editor',       '拥有本人文章采编、提交审核及媒资上传权限');

-- 2. 初始用户 (明文密码均为: 123456)
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`, `dept_name`, `email`, `phone`, `status`) VALUES
(1, 'admin',  '$2a$10$84qjuTMWeQ1RbKTYfJM/Fu5UXG.fp8DrKU54alvIzwXOv/NkEBLGO', '系统管理员', '信息中心', 'admin@cms.com',  '13800000001', 1),
(2, 'chief',  '$2a$10$84qjuTMWeQ1RbKTYfJM/Fu5UXG.fp8DrKU54alvIzwXOv/NkEBLGO', '张主编',     '内容部',   'chief@cms.com',  '13800000002', 1),
(3, 'editor', '$2a$10$84qjuTMWeQ1RbKTYfJM/Fu5UXG.fp8DrKU54alvIzwXOv/NkEBLGO', '李编辑',     '采编一组', 'editor@cms.com', '13800000003', 1);

-- 3. 用户角色绑定
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES
(1, 1),
(2, 2),
(3, 3);

-- 4. 菜单与按钮权限树 (严格对齐 SRS 6.2 节权限标识)
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `menu_type`, `path`, `perms`, `sort_order`, `is_visible`) VALUES
-- 顶级菜单/目录
(1,  0, '数据看板',   'C', '/admin/dashboard',          'cms:dashboard:view',  1, 1),
(2,  0, '内容管理',   'M', NULL,                        NULL,                  2, 1),
(3,  0, '门户与媒资', 'M', NULL,                        NULL,                  3, 1),
(4,  0, '互动与回收', 'M', NULL,                        NULL,                  4, 1),
(5,  0, '系统管理',   'M', NULL,                        NULL,                  5, 1),

-- 内容管理子菜单
(21, 2, '分类管理',   'C', '/admin/cms/categories',     'cms:category:list',   1, 1),
(22, 2, '文章管理',   'C', '/admin/cms/articles',       'cms:article:list',    2, 1),
(23, 2, '审核中心',   'C', '/admin/cms/audits',         'cms:article:audit',   3, 1),

-- 门户与媒资子菜单
(31, 3, '媒资素材库', 'C', '/admin/cms/media',          'cms:media:list',      1, 1),
(32, 3, '站点配置',   'C', '/admin/cms/site-config',    'cms:site:config',     2, 1),
(33, 3, '轮播与公告', 'C', '/admin/cms/banners',        'cms:site:banner',     3, 1),

-- 互动与回收子菜单
(41, 4, '评论管理',   'C', '/admin/cms/comments',       'cms:comment:list',    1, 1),
(42, 4, '敏感词库',   'C', '/admin/cms/sensitive',      'cms:sensitive:list',  2, 1),
(43, 4, '内容回收站', 'C', '/admin/cms/recycle',        'cms:recycle:list',    3, 1),

-- 系统管理子菜单
(51, 5, '用户管理',   'C', '/admin/sys/users',          'sys:user:list',       1, 1),
(52, 5, '角色管理',   'C', '/admin/sys/roles',          'sys:role:list',       2, 1),
(53, 5, '菜单权限',   'C', '/admin/sys/menus',          'sys:menu:list',       3, 1),
(54, 5, '操作日志',   'C', '/admin/sys/operlogs',       'sys:log:list',        4, 1),

-- 按钮级细粒度权限 (F)
-- 分类按钮
(211, 21, '分类新增',   'F', NULL, 'cms:category:add',       1, 0),
(212, 21, '分类编辑',   'F', NULL, 'cms:category:edit',      2, 0),
(213, 21, '分类启停',   'F', NULL, 'cms:category:status',    3, 0),
(214, 21, '分类删除',   'F', NULL, 'cms:category:delete',    4, 0),
-- 文章按钮
(221, 22, '文章新增',   'F', NULL, 'cms:article:add',        1, 0),
(222, 22, '文章编辑',   'F', NULL, 'cms:article:edit',       2, 0),
(223, 22, '文章删除',   'F', NULL, 'cms:article:delete',     3, 0),
(224, 22, '文章批量操作', 'F', NULL, 'cms:article:batch',    4, 0),
-- 媒资按钮
(311, 31, '媒资上传',   'F', NULL, 'cms:media:upload',       1, 0),
(312, 31, '媒资删除',   'F', NULL, 'cms:media:delete',       2, 0),
-- 评论/敏感词/回收站按钮
(411, 41, '评论管理操作', 'F', NULL, 'cms:comment:manage',   1, 0),
(421, 42, '敏感词维护',   'F', NULL, 'cms:sensitive:manage', 1, 0),
(431, 43, '回收站操作',   'F', NULL, 'cms:recycle:manage',   1, 0),
-- 系统管理按钮
(511, 51, '用户维护',   'F', NULL, 'sys:user:manage',        1, 0),
(521, 52, '角色维护',   'F', NULL, 'sys:role:manage',        1, 0),
(531, 53, '菜单维护',   'F', NULL, 'sys:menu:manage',        1, 0);

-- 5. 角色菜单权限分配
-- 超级管理员 (role_id = 1): 全部菜单与按钮
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, `id` FROM `sys_menu`;

-- 主编/审核员 (role_id = 2): 除系统管理外的全部业务权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(2, 1),
(2, 2), (2, 21), (2, 22), (2, 23),
(2, 211), (2, 212), (2, 213), (2, 214),
(2, 221), (2, 222), (2, 223), (2, 224),
(2, 3), (2, 31), (2, 32), (2, 33), (2, 311), (2, 312),
(2, 4), (2, 41), (2, 42), (2, 43), (2, 411), (2, 421), (2, 431);

-- 内容编辑 (role_id = 3): 数据看板、分类仅查看、文章采编、媒资查看上传删除本人
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(3, 1),
(3, 2), (3, 21), (3, 22), (3, 221), (3, 222), (3, 223),
(3, 3), (3, 31), (3, 311), (3, 312);

-- 6. 初始分类数据
INSERT INTO `cms_category` (`id`, `parent_id`, `name`, `description`, `sort_order`, `status`) VALUES
(1, 0, '公司动态', '企业新闻、战略发布与重要通知', 1, 1),
(2, 0, '技术专栏', '架构设计、工程实践与前沿技术分享', 2, 1),
(3, 0, '产品发布', '新产品上线与版本迭代日志', 3, 1),
(4, 2, 'Java 后端', 'SSM、Spring、MyBatis-Plus 实战文章', 1, 1),
(5, 2, 'Web 前端', '原生 HTML5、CSS3 与 ES6 工程实践', 2, 1);

-- 7. 初始站点配置与公告
INSERT INTO `cms_site_config` (`config_key`, `config_value`, `type`, `title`, `link_url`, `sort_order`, `status`) VALUES
('site_name',      '企业级 CMS 内容管理门户', 'site',   '站点名称', NULL, 1, 1),
('site_logo',      '/static/img/logo.svg',     'site',   '站点Logo', NULL, 2, 1),
('site_copyright', '© 2026 Enterprise CMS. All Rights Reserved.', 'site', '底部版权', NULL, 3, 1),
('site_icp',       '京ICP备2026000001号',       'site',   'ICP备案号', NULL, 4, 1),
('site_keywords',  '企业CMS,内容管理系统,SSM,Java', 'site', 'SEO关键词', NULL, 5, 1),
('notice_1',       '欢迎访问企业级 CMS 门户！系统现已支持多级审核、定时发布与敏感词风控。', 'notice', '系统上线公告', '/', 1, 1);

-- 8. 初始敏感词示例
INSERT INTO `cms_sensitive_word` (`word`, `replace_char`, `strategy`) VALUES
('垃圾广告', '***', 1),
('刷单兼职', '***', 1),
('违禁词测试', '***', 2);
