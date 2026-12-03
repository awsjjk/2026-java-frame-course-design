# PetCare 智慧宠物医院综合诊疗与服务平台（`petcare-ssm`）

> 《Java 框架技术（一）》课程项目设计 · 基于纯注解 SSM + MyBatis-Plus 整合升级的企业级前后端分离项目

## 1. 项目简介

**PetCare** 是一套面向宠物医院与宠物寄养机构的综合诊疗与服务管理平台，采用前后端分离架构（后端纯 Java Config SSM 提供 RESTful JSON API，前端原生 H5 + Fetch API 交互），支持 **宠主（`OWNER`）**、**执业兽医（`DOCTOR`）**、**前台/护工（`STAFF`）**、**系统管理员（`ADMIN`）** 四类角色协同作业。

### 核心工程亮点

- **纯注解 SSM 架构与父子容器隔离**：基于 `WebInitializer` + `SpringConfig`（根容器）+ `SpringMvcConfig`（Web 子容器），彻底消除 `web.xml` 样板配置与父子容器重复扫描问题。
- **认证与授权职责解耦**：`AuthInterceptor` 负责 JWT 鉴权与退出登录黑名单（`TokenBlacklist`）校验；基于 **Spring AOP** 的 `RequireRoleAspect`（`@RequireRole`）实现细粒度接口角色权限控制。
- **AOP 操作审计日志持久化**：`AuditLogAspect` 环绕拦截 `@AuditLog` 写操作，结合 `AuditLogPersistencePort` 与 `Propagation.REQUIRES_NEW` 独立事务将操作记录落库至 `sys_audit_log` 表，异常时自动降级为 Log4j 输出，并提供管理员分页检索接口。
- **16 张核心业务表 + 1 张审计日志表**：严格遵循外键约束、联合索引、状态机枚举与逻辑删除规范，业务列表查询采用 MyBatis XML `JOIN` 与 `<collection>` 映射规避 N+1 查询。
- **跨模块垂直分包与门面契约**：全系统按 `user` / `clinic` / `boarding` / `finance` 四个业务包并行开发，跨模块仅通过 Facade Service 接口通信，严禁跨调 Mapper。

---

## 2. 技术栈与版本锁定

| 层级 | 技术选型 | 版本 | 说明 |
| --- | --- | --- | --- |
| JDK | OpenJDK / Oracle JDK | `11`（支持 JDK 11/17 构建） | `maven.compiler.release=11`，UTF-8 |
| Web 容器 | Apache Tomcat | `9.0.x` | `javax.servlet-api 4.0.1`（`provided`） |
| 核心框架 | Spring Framework / Spring MVC | `5.3.39` | 纯 Java Config、`spring-aspects` AOP |
| 持久层 | MyBatis-Plus | `3.5.3.1` | `BaseMapper` + 原生 XML + `PaginationInnerInterceptor` |
| 数据库与连接池 | MySQL + Alibaba Druid | `8.0.33` / `1.2.20` | InnoDB + `utf8mb4` |
| 序列化与校验 | Jackson + Hibernate Validator | `2.15.3` / `6.2.5.Final` | `JavaTimeModule` + JSR-303 参数校验 |
| 安全认证 | JJWT + jBCrypt | `0.11.5` / `0.4` | 无状态 JWT + BCrypt 密码加盐哈希 + 退出黑名单 |
| 测试框架 | JUnit 5 + Spring Test + H2 | `5.10.2` / `2.2.224` | MockMvc 端到端集成测试 |

---

## 3. 团队分工与工程目录

```text
petcare-ssm/
├── pom.xml                                # Maven 构建与依赖管理（打包为 petcare-ssm.war）
├── README.md                              # 项目说明与部署启动指南
├── docs/
│   ├── REQUIREMENTS.md                    # 需求分析文档（含模块 A 详述与全系统用例）
│   ├── DESIGN.md                          # 系统详细设计说明书（冻结基线）
│   ├── DIAGRAMS.md                        # 系统架构图、16+1 表 E-R 图、核心业务流程图
│   ├── FINAL-REPORT.md                    # 课程项目设计结题报告
│   └── MODULE-D.md                        # 模块 D 库存与财务实现说明
├── sql/
│   ├── petcare_init.sql                   # 全库建表脚本（16 张业务表 + sys_audit_log + 角色种子）
│   └── module-d-seed.sql                  # 模块 D 药品耗材演示种子数据
├── frontend/                              # 前后端分离原生 H5 前端
│   ├── index.html
│   ├── css/app.css
│   └── js/                                # api.js / app.js / constants.js / ui.js / pages-*.js
└── src/
    ├── main/java/com/petcare/
    │   ├── config/                        # SpringConfig, SpringMvcConfig, WebInitializer
    │   ├── common/                        # 注解、AOP 切面、拦截器、全局异常处理、JWT/黑名单工具
    │   ├── user/                          # 【模块 A】用户权限、宠物档案、免疫预警、审计日志查询
    │   ├── clinic/                        # 【模块 B】医生排班、在线挂号、电子病历与处方
    │   ├── boarding/                      # 【模块 C】寄养笼位、寄养订单、每日照护日志、服务评价
    │   └── finance/                       # 【模块 D】药品库存、出入库流水、统一账单、营收报表
    ├── main/resources/
    │   ├── jdbc.properties                # 数据库与上传路径配置（支持环境变量占位符）
    │   ├── log4j.properties               # Log4j 日志与 Mapper SQL 调试输出
    │   └── mapper/{user,clinic,boarding,finance}/  # 各模块 MyBatis XML 映射
    └── test/                              # JUnit 5 + MockMvc + H2 集成测试与测试建表脚本
```

---

## 4. 模块 A 核心接口速查（用户权限、宠物档案、免疫预警与审计日志）

| 接口路径 | 方法 | 权限要求（AOP `@RequireRole`） | 说明 |
| --- | --- | --- | --- |
| `/api/auth/register` | `POST` | 公开 | 宠主自助注册（自动绑定 `OWNER`） |
| `/api/auth/login` | `POST` | 公开 | 统一账号密码登录，签发 JWT |
| `/api/auth/logout` | `POST` | 已登录 | 退出登录，将当前 Token 加入服务端黑名单 |
| `/api/auth/me` | `GET` | 已登录 | 获取当前登录用户脱敏资料 |
| `/api/users/staff` | `POST` | `ADMIN` | 创建院内员工账号（医生/前台/管理员） |
| `/api/users` | `GET` | `ADMIN`, `STAFF` | 多条件分页检索用户（角色/关键词/状态） |
| `/api/users/doctors` | `GET` | 已登录 | 查询活跃执业兽医列表 |
| `/api/users/roles` | `GET` | `ADMIN` | 查询系统角色字典列表 |
| `/api/users/{userId}/status` | `PUT` | `ADMIN` | 启用/禁用指定用户账号 |
| `/api/users/{userId}/role` | `PUT` | `ADMIN` | 管理员分配/修改用户角色（防自我降级） |
| `/api/pets` | `POST` / `GET` | 写：`OWNER`/`STAFF`/`ADMIN`；读：已登录 | 宠物建档与分页检索（宠主自动隔离本人数据） |
| `/api/pets/{petId}` | `PUT` / `DELETE` | `OWNER`, `STAFF`, `ADMIN` | 编辑与逻辑删除宠物档案（含归属防越权校验） |
| `/api/vaccines` | `POST` / `GET` | 写：`DOCTOR`/`STAFF`/`ADMIN`；读：已登录 | 免疫/驱虫记录录入与分页查询 |
| `/api/vaccines/alerts` | `GET` | 已登录 | 查询未来 30 天内到期或已超期的免疫预警 |
| `/api/audit-logs` | `GET` | `ADMIN` | 分页查询 `sys_audit_log` 系统操作审计日志 |

---

## 5. 快速部署与运行指南

### 5.1 初始化 MySQL 8.0 数据库

```bash
mysql -u root -p < sql/petcare_init.sql
mysql -u root -p petcare_db < sql/module-d-seed.sql
```

> 说明：`petcare_init.sql` 会自动创建 `petcare_db` 数据库、16 张业务表、1 张 `sys_audit_log` 审计表以及 4 条固定角色数据（`role_id` 1~4）。如需创建初始管理员账号，可在注册或通过 SQL 插入 BCrypt 哈希密码的 `ADMIN` 记录。

### 5.2 配置数据库连接与上传目录

配置文件位于 [src/main/resources/jdbc.properties](file:///a:/git/2026-java-frame-course-design/src/main/resources/jdbc.properties)，支持通过环境变量或 JVM `-D` 参数覆盖：

```properties
jdbc.driver=${PETCARE_DB_DRIVER:com.mysql.cj.jdbc.Driver}
jdbc.url=${PETCARE_DB_URL:jdbc:mysql://localhost:3306/petcare_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8}
jdbc.username=${PETCARE_DB_USERNAME:root}
jdbc.password=${MYSQL_PASSWORD:}
upload.base.dir=${PETCARE_UPLOAD_DIR:./uploads}
```

### 5.3 构建打包与运行测试

```bash
# 运行 JUnit 5 + H2 集成测试（无需本地启动 MySQL）
mvn test

# 打包为 WAR 文件（输出至 target/petcare-ssm.war）
mvn clean package -DskipTests
```

将 `target/petcare-ssm.war` 部署至 **Apache Tomcat 9.0.x** 的 `webapps/` 目录并启动容器，默认服务地址为：
`http://localhost:8080/petcare-ssm`

### 5.4 启动前端页面

直接通过静态服务器（如 VS Code Live Server、`npx serve frontend` 或 `python -m http.server 5500 --directory frontend`）打开 [frontend/index.html](file:///a:/git/2026-java-frame-course-design/frontend/index.html)，在页面顶部可随时配置后端服务地址（默认 `http://localhost:8080/petcare-ssm`）。

---

## 6. 项目文档导航

- 需求分析文档：[docs/REQUIREMENTS.md](file:///a:/git/2026-java-frame-course-design/docs/REQUIREMENTS.md)
- 系统设计图（架构图、E-R 图、业务流程图）：[docs/DIAGRAMS.md](file:///a:/git/2026-java-frame-course-design/docs/DIAGRAMS.md)
- 详细设计说明书（冻结基线）：[docs/DESIGN.md](file:///a:/git/2026-java-frame-course-design/docs/DESIGN.md)
- 课程项目设计结题报告：[docs/FINAL-REPORT.md](file:///a:/git/2026-java-frame-course-design/docs/FINAL-REPORT.md)
- 模块 D 实现说明：[docs/MODULE-D.md](file:///a:/git/2026-java-frame-course-design/docs/MODULE-D.md)
