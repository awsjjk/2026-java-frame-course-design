# 企业级 CMS 内容管理系统（Enterprise CMS）

《JAVA框架技术(一)》课程项目设计作品 —— 基于 **SSM（Spring 5.3 + Spring MVC + MyBatis-Plus 3.5.7）** 与 **纯原生 HTML5 / CSS3 / ES6 / JSP（JSTL/EL）** 构建的全生命周期企业级内容管理系统。

---

## 1. 核心特性

- **RBAC 权限与安全底座（`com.cms.system` / `com.cms.common`）**
  - 用户注册、登录、退出、修改密码（BCrypt 加密）、用户/角色/菜单权限树管理。
  - `LoginInterceptor` 登录态拦截 + Spring AOP `@RequiresPerm` 细粒度接口权限校验 + `@Log` 操作审计日志（自动脱敏密码字段）。
  - Hibernate Validator（JSR-303）参数校验 + `GlobalExceptionHandler` 统一异常处理（自动区分 API JSON 与 JSP 错误页）。
- **多级分类、文章采编与审核流（`com.cms.content`）**
  - 无限级分类树（内存组装防 N+1）、同级唯一校验、状态启停联动、关联删除保护。
  - 文章高级分页与多维白名单排序、批量发布/下架/逻辑删除、Jsoup 富文本 XSS 防护、MyBatis-Plus `@Version` 乐观锁防并发覆盖、历史版本快照与一键回滚。
  - 6 态内容审核状态机（草稿 / 待审核 / 已发布 / 已驳回 / 定时待发 / 已下架）与 CAS 防并发审核流转。
- **统一媒资库、站点配置与企业门户（`com.cms.portal`）**
  - 文件后缀与分类型大小白名单上传、UUID 防覆盖存储、MD5 秒传去重、文章与站点引用检测防误删。
  - 站点信息、Logo、SEO、轮播图与站内公告动态配置。
  - 纯原生 JSP 服务端渲染门户前台（首页、分类列表、全站检索、文章详情、浏览量原子递增、上下篇导航）。
- **互动风控、定时调度与数据看板（`com.cms.interact`）**
  - 二级楼中楼评论与内存 DFA 确定有限状态自动机敏感词引擎（支持替换与拦截双策略及热刷新）。
  - Spring `@Scheduled` 定时自动发布与到期自动下架任务。
  - 逻辑删除回收站（单个/批量一键恢复、事务级彻底物理删除）与原生 HTML5 `<canvas>` + CSS 数据统计看板。

---

## 2. 技术栈

| 层级 | 技术选型 | 版本 / 说明 |
| :--- | :--- | :--- |
| 运行环境 | JDK / Tomcat | JDK 17 / Apache Tomcat 9（兼容 Jetty 9.4 开发插件） |
| 后端框架 | Spring / Spring MVC | 5.3.39（IOC、DI、AOP、声明式事务、定时任务） |
| 持久层 | MyBatis-Plus / Druid | MyBatis-Plus 3.5.7 / Druid 1.2.23 |
| 数据库 | MySQL | 8.0（InnoDB、`utf8mb4`，14 张规范关联表） |
| 安全与校验 | jBCrypt / Jsoup / Hibernate Validator | 密码加盐哈希、富文本 XSS 清洗、JSR-303 参数校验 |
| 前端技术 | 纯原生 HTML5 + CSS3 + ES6 `fetch` + JSP/JSTL/EL | 零第三方前端框架，JSP 零 `<% ... %>` 脚本片段 |
| 构建与测试 | Maven / JUnit 4 / ApiFox | Maven 3.8+ 打包 `cms.war`，支持 ApiFox 全链路联调 |

---

## 3. 项目工程结构

```text
2026-java-frame-course-design/
├── docs/                                # 需求规格、接口文档、部署文档、建表 SQL、课程设计报告及图表
│   ├── sql/cms_init.sql                 # MySQL 8.0 建表与初始化种子数据脚本（14 张表）
│   ├── 需求规格说明书.md                 # 详细需求规格说明书（SRS）
│   ├── 接口联调文档.md                   # 全量 RESTful API 与 ApiFox 联调指南
│   ├── 部署文档.md                       # 环境搭建、打包部署与运维排查手册
│   ├── 模块B-设计与实现说明.md
│   └── 模块C-设计与实现说明.md
├── pom.xml                              # Maven 依赖与 WAR/Jetty 构建配置
└── src/
    ├── main/
    │   ├── java/com/cms/
    │   │   ├── common/                  # 公共底座（注解、AOP、MP配置、异常、拦截器、统一返回、工具类）
    │   │   ├── system/                  # 模块一：账号认证、RBAC 权限与操作审计日志
    │   │   ├── content/                 # 模块二：多级分类、文章采编、历史版本与多级审核
    │   │   ├── portal/                  # 模块三：统一媒资库、站点轮播配置与企业门户前台
    │   │   └── interact/                # 模块四：评论风控、DFA 敏感词、定时任务、回收站与看板
    │   ├── resources/
    │   │   ├── mapper/                  # 按模块分目录的 MyBatis XML（system/content/portal/interact）
    │   │   ├── spring/                  # spring-dao.xml、spring-service.xml、spring-mvc.xml
    │   │   ├── db.properties            # 数据库连接与上传目录配置
    │   │   └── logback.xml              # SLF4J + Logback 日志配置
    │   └── webapp/
    │       ├── static/                  # 纯原生 CSS3 与 ES6 JS（request.js、admin.js）
    │       └── WEB-INF/views/           # 原生 JSP 视图（admin/、portal/、common/、error/）
    └── test/java/com/cms/               # JUnit 单元测试套件
```

---

## 4. 快速启动

1. **初始化数据库**：在 MySQL 8.0 中执行 [docs/sql/cms_init.sql](docs/sql/cms_init.sql)，自动创建 `enterprise_cms` 库及 14 张表与初始数据。
2. **配置数据库连接**：设置环境变量 `MYSQL_PASSWORD`（或在 `src/main/resources/db.properties` 中调整 `jdbc.url`、`jdbc.username`、`jdbc.password`）。
3. **启动应用**（任选一种方式）：
   - **方式 A（内置 Jetty 快速运行）**：
     ```bash
     mvn jetty:run
     ```
   - **方式 B（打包部署至 Tomcat 9）**：
     ```bash
     mvn clean package
     ```
     将生成的 `target/cms.war` 拷贝至 Tomcat 9 的 `webapps/` 目录并启动 Tomcat。
4. **访问地址与默认账号**：
   - 企业门户前台：`http://localhost:8080/cms/`
   - 后台管理登录：`http://localhost:8080/cms/admin/login`
   - 健康检查探针：`http://localhost:8080/cms/api/health`

| 角色 | 账号 | 默认密码 | 权限范围 |
| :--- | :---: | :---: | :--- |
| 超级管理员 | `admin` | `123456` | 全系统管理与业务权限 |
| 主编 / 审核员 | `chief` | `123456` | 分类、文章、审核、批量、媒资、站点与风控权限 |
| 内容编辑 | `editor` | `123456` | 个人文章采编、提交审核及媒资上传权限 |

---

## 5. 文档导航

- 详细需求规格说明书：[docs/需求规格说明书.md](docs/需求规格说明书.md)
- 全量 RESTful 接口联调文档：[docs/接口联调文档.md](docs/接口联调文档.md)
- 部署与运维手册：[docs/部署文档.md](docs/部署文档.md)
- 数据库初始化脚本：[docs/sql/cms_init.sql](docs/sql/cms_init.sql)
