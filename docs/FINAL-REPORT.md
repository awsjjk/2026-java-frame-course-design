# 《Java 框架技术（一）》课程项目设计结题报告

**项目名称**：PetCare 智慧宠物医院综合诊疗与服务平台（`petcare-ssm`）  
**架构模式**：前后端分离 · 纯 Java Config SSM + MyBatis-Plus  
**文档定位**：课程设计总报告（重点详述公共安全底座与模块 A 实现，涵盖全系统协作方案）

---

## 一、项目概述

PetCare 是基于实验二 SSM 整合进一步升级的企业级前后端分离业务平台，围绕宠物医院“**用户与宠物档案（模块 A）— 在线挂号与门诊诊疗（模块 B）— 宠物寄养与照护服务（模块 C）— 药品库存与财务结算（模块 D）**”四大核心场景构建完整业务闭环。

项目采用 4 人垂直分包并行开发模式，全库共设计 **16 张强关联核心业务表 + 1 张 `sys_audit_log` 系统操作审计表**，统一通过 RESTful JSON 接口对外提供服务，并配套开发了原生 H5 前端（`frontend/`）与 JUnit 5 + MockMvc + H2 自动化集成测试体系。

### 团队模块分工

| 模块 | 包路径 | 核心职责 | 关联数据表 |
| --- | --- | --- | --- |
| **公共骨架** | `com.petcare.config`, `com.petcare.common` | 纯注解 SSM 容器配置、JWT 认证、AOP 权限校验与审计日志、统一异常与响应 | `sys_audit_log` |
| **模块 A（重点）** | `com.petcare.user` | 注册/登录/退出、员工与角色分配、宠物档案与防越权、免疫 30 天预警、审计日志查询、跨模块门面 | `sys_role`, `sys_user`, `pet_profile`, `pet_vaccine_record`, `sys_audit_log` |
| **模块 B** | `com.petcare.clinic` | 医生排班、在线挂号与退号、叫号接诊、电子病历与处方联动扣库生单 | `doctor_schedule`, `clinic_appointment`, `medical_record`, `prescription_item` |
| **模块 C** | `com.petcare.boarding` | 寄养笼位状态机、日期区间防冲突预约、入住/退房、每日照护打卡与服务评价 | `boarding_cage`, `boarding_order`, `boarding_care_log`, `service_review` |
| **模块 D** | `com.petcare.finance` | 药品与耗材库、出入库流水、统一账单幂等生成与收银核销、全院营收报表 | `inventory_item`, `stock_log`, `bill_order`, `bill_detail` |

---

## 二、技术选型依据

1. **Spring 5.3.39 + Spring MVC（纯 Java Config）**：相比传统 XML 配置，采用 `WebInitializer` + `SpringConfig` + `SpringMvcConfig` 具备编译期类型检查、父子容器边界清晰、无 `web.xml` 样板冗余的优势，并原生支持 `@EnableAspectJAutoProxy` 切面编程与声明式事务。
2. **MyBatis-Plus 3.5.3.1**：在保留原生 MyBatis XML 处理复杂多表 `JOIN` 与 `<collection>` 聚合能力的同时，利用 `BaseMapper`、`LambdaQueryWrapper` 减少单表 CRUD 样板代码，通过 `PaginationInnerInterceptor` 实现高效物理分页。
3. **Alibaba Druid 1.2.20 + MySQL 8.0**：Druid 提供成熟的连接池管理与超时保护；MySQL 8.0 InnoDB 引擎支持行级锁、事务 ACID 与严格外键约束。
4. **JJWT 0.11.5 + jBCrypt 0.4 + 服务端黑名单**：适应前后端分离架构的无状态鉴权需求，同时通过 `TokenBlacklist` 弥补纯 JWT 退出登录后无法立即失效的短板；BCrypt 自动加盐哈希防止彩虹表破解。
5. **Hibernate Validator 6.2.5 + Jackson 2.15.3**：配合 `@Validated` 与 `GlobalExceptionHandler` 实现声明式入参校验与统一错误提示；注册 `JavaTimeModule` 统一 `LocalDate` / `LocalDateTime` 的序列化格式（`GMT+8`）。
6. **JUnit 5 + Spring Test (MockMvc) + H2 内存库**：无需依赖外部 MySQL 即可完成 Controller → AOP → Service → Mapper → SQL 全链路集成测试，支持快速回归验证。

---

## 三、需求分析摘要

本项目围绕 `OWNER`（宠主）、`DOCTOR`（执业兽医）、`STAFF`（前台/护工）、`ADMIN`（系统管理员）四类角色设计功能边界与数据隔离规则，完整需求清单与验收标准见 [docs/REQUIREMENTS.md](file:///a:/git/2026-java-frame-course-design/docs/REQUIREMENTS.md)，架构图、16+1 表 E-R 图及核心业务流程图见 [docs/DIAGRAMS.md](file:///a:/git/2026-java-frame-course-design/docs/DIAGRAMS.md)。

---

## 四、数据库架构与设计亮点

完整建表脚本见 [sql/petcare_init.sql](file:///a:/git/2026-java-frame-course-design/sql/petcare_init.sql)，核心设计亮点如下：

1. **多表规范化关联，杜绝单表开发**：全系统按 4×4 强关联表 + 1 张 `sys_audit_log` 审计表建模，所有关联关系均配置物理外键与语义化命名（如 `fk_user_role`、`fk_pet_owner`、`fk_vaccine_pet`、`fk_vaccine_operator`）。
2. **高频检索联合索引**：针对模块 A 高频场景建立 `uk_username`、`uk_phone`、`idx_role_status (role_id, status)`、`idx_owner_deleted (owner_id, is_deleted)`、`idx_pet_next_due (pet_id, next_due_date)`、`idx_module_status (module, status)`、`idx_user_time (user_id, created_at)` 等索引，避免全表扫描。
3. **逻辑删除与快照保护**：宠物档案（`pet_profile`）、药品库存（`inventory_item`）、寄养笼位（`boarding_cage`）采用 `is_deleted` 逻辑删除，保障历史病历、账单与寄养记录外键完整性；处方单价与寄养日单价采用快照字段冻结历史交易金额。
4. **规避 N+1 查询**：模块 A 的用户分页（`SysUserMapper.xml` 关联 `sys_role`）、宠物分页（`PetProfileMapper.xml` 关联 `sys_user`）、免疫预警分页（`PetVaccineRecordMapper.xml` 三表关联 `pet_profile` 与双 `sys_user`）以及模块 D 的账单详情（`BillOrderMapper.xml` `<collection>` 映射 `bill_detail`）均采用单条 `JOIN` SQL 完成组装，彻底消除循环查库。

---

## 五、核心功能详解（重点：模块 A 与公共安全底座）

### 5.1 认证与会话生命周期（注册 / 登录 / 退出）

- **注册与登录**：[AuthController.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/controller/AuthController.java) 与 [AuthServiceImpl.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/impl/AuthServiceImpl.java) 实现用户名与手机号唯一校验、BCrypt 加密入库、禁用账号拦截及 HS256 JWT 签发。
- **退出登录与 Token 黑名单**：调用 `POST /api/auth/logout` 后，提取 Bearer Token 并写入 [TokenBlacklist.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/common/util/TokenBlacklist.java)（基于 `ConcurrentHashMap<String, Long>` 记录过期时间戳并惰性清理过期项）。[AuthInterceptor.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/common/interceptor/AuthInterceptor.java) 在每次请求解析 Token 前先校验黑名单，实现退出即失效。

### 5.2 基于 Spring AOP 的细粒度接口权限校验

- 自定义注解 `@RequireRole`（支持标注在 Controller 类或方法上），配合 [RequireRoleAspect.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/common/aop/RequireRoleAspect.java)（`@Aspect @Component @Order(2)`）通过 `@Before` 切点拦截受保护接口。
- 拦截器 `AuthInterceptor` 仅负责“你是谁”（身份认证并填充 `UserContext`），AOP 切面 `RequireRoleAspect` 负责“你能做什么”（角色授权，不匹配抛出 `BizCode.FORBIDDEN = 10003`），实现认证与授权职责彻底解耦。

### 5.3 人员管理与管理员角色分配

- [UserController.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/controller/UserController.java) 与 [UserServiceImpl.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/impl/UserServiceImpl.java) 提供员工创建、多条件分页检索、活跃医生列表、角色字典（`GET /api/users/roles`）、账号启停（`PUT /api/users/{userId}/status`）与角色动态分配（`PUT /api/users/{userId}/role`）。
- 角色分配时内置安全护栏：若管理员尝试将当前登录的自身账号修改为非 `ADMIN` 角色，直接抛出 `BizCode.PARAM_ERROR` 防止系统失去管理员权限。

### 5.4 宠物档案防越权与免疫 30 天到期预警

- [PetServiceImpl.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/impl/PetServiceImpl.java) 在列表查询与编辑/删除操作中对 `OWNER` 角色强制执行 `owner_id == currentUserId` 归属校验，跨宠主操作立即抛出 `BizCode.PET_NOT_OWNED (20004)`。
- [VaccineServiceImpl.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/impl/VaccineServiceImpl.java) 校验 `nextDueDate >= vaccinatedDate`，在预警接口中筛选未来 30 天内到期及已超期记录，动态计算剩余天数 `daysRemaining` 与 `expired` 标志。

### 5.5 AOP 操作审计日志落库与查询

- [AuditLogAspect.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/common/aop/AuditLogAspect.java)（`@Order(1)`）环绕拦截所有 `@AuditLog` 写接口，记录模块、操作描述、操作人、角色、HTTP 方法与 URI、状态（`SUCCESS`/`FAIL`）、失败摘要与耗时，同步输出 Log4j 并通过 [AuditLogPersistencePort.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/common/service/AuditLogPersistencePort.java) 回调 [AuditLogServiceImpl.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/impl/AuditLogServiceImpl.java) 落库至 `sys_audit_log`。
- 管理员可通过 [AuditLogController.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/controller/AuditLogController.java)（`GET /api/audit-logs`）按模块、状态与关键词分页检索审计记录。

### 5.6 跨模块门面服务（`UserFacadeService`）与 B/C/D 协同

- 模块 A 通过 [UserFacadeService.java](file:///a:/git/2026-java-frame-course-design/src/main/java/com/petcare/user/service/UserFacadeService.java) 向下游模块暴露 `getUserSimpleById`、`verifyPetOwnership`、`verifyActiveDoctor`，模块 C（寄养）与模块 D（库存/财务）通过该门面完成跨模块校验，零直接 Mapper 耦合。

---

## 六、开发重难点与解决方案

| 重难点 | 问题表现与根因分析 | 解决方案 |
| --- | --- | --- |
| **1. SSM 父子容器重复扫描** | 原 `SpringConfig` 扫描了整个 `com.petcare.common`，与 `SpringMvcConfig` 扫描的 `common.controller/aop/exception/interceptor` 重叠，导致拦截器、切面与异常处理器在父子容器中各创建一份实例。 | 将 `SpringConfig` 收窄为精准扫描 `com.petcare.common.service` 及四大模块 `service` 包，确保父子容器 Bean 100% 互斥。 |
| **2. 越权失败与业务回滚导致审计日志丢失** | 若权限校验在审计切面外层，越权请求无法留下审计记录；若审计落库与业务共享同一事务，业务抛出异常回滚时会连带回滚 `FAIL` 审计日志。 | 将 `AuditLogAspect` 设为 `@Order(1)`、`RequireRoleAspect` 设为 `@Order(2)`，并在 `AuditLogServiceImpl.record()` 上声明 `@Transactional(propagation = Propagation.REQUIRES_NEW)` 独立事务落库；同时切面内部 `try-catch` 降级保护，确保审计异常不拖垮主业务。 |
| **3. 无状态 JWT 退出后仍可复用** | 纯 JWT 在过期前始终有效，前端仅删除 `localStorage` 无法阻止已泄露 Token 继续调用接口。 | 引入 `TokenBlacklist` 记录主动退出的 Token 及过期时间戳，拦截器优先查黑名单，并在写入/校验时自动清理过期条目防止内存泄漏。 |
| **4. 跨模块支付回调事务冲突** | 模块 D 支付账单后回调模块 C 更新寄养订单状态，若在同一事务内子回调异常会触发 `UnexpectedRollbackException`。 | 支付核销采用事务 `afterCommit` 钩子 + `REQUIRES_NEW` 独立事务通知寄养订单完成（见 `BoardingCompletionNotifier`）。 |
| **5. 多表查询 N+1 性能瓶颈** | 列表接口若先分页查主表再循环查关联用户/角色/宠物表，会产生 $1 + N$ 次 SQL 往返。 | 在 `SysUserMapper.xml`、`PetProfileMapper.xml`、`PetVaccineRecordMapper.xml`、`BoardingOrderMapper.xml`、`BillOrderMapper.xml` 中全部改写为单次 `JOIN` / `<collection>` 查询并配合联合索引。 |

---

## 七、测试与验收情况

- **模块 A 自动化集成测试**（[ModuleAIntegrationTest.java](file:///a:/git/2026-java-frame-course-design/src/test/java/com/petcare/user/ModuleAIntegrationTest.java)）：基于 Spring Test `MockMvc` + H2 内存库覆盖 4 大端到端测试套件：
  1. `authRegisterLoginMeAndDisabledCheck`：注册、重复注册拦截、错密拦截、登录、`/me` 鉴权与禁用拦截；
  2. `staffCreationRbacAndDoctorsList`：员工创建、RBAC 越权拦截、医生列表、分页筛选与 `UserFacadeService.verifyActiveDoctor`；
  3. `petCrudOwnershipAndVaccineAlerts`：宠物 CRUD、跨宠主越权拦截（`20004`）、医生录免疫、30 天到期预警隔离、逻辑删除与脱敏查询；
  4. `logoutRoleAssignmentAopAndAuditLogQuery`：退出登录黑名单失效、AOP `@RequireRole` 拦截、角色字典与动态角色分配、防管理员自我降级、`sys_audit_log` 成功/失败落库与分页查询。
- **模块 C / D 自动化集成测试**：[ModuleCIntegrationTest.java](file:///a:/git/2026-java-frame-course-design/src/test/java/com/petcare/boarding/ModuleCIntegrationTest.java) 与 [ModuleDIntegrationTest.java](file:///a:/git/2026-java-frame-course-design/src/test/java/com/petcare/finance/ModuleDIntegrationTest.java) 均已完备。
- **前端联调校验**：原生 H5 前端已完整对接模块 A 登录/注册/退出、宠物档案、免疫预警、人员管理与角色分配弹窗、操作审计日志筛选分页视图，全部 JS 文件通过语法校验。

---

## 八、AI 辅助开发与代码优化总结

在项目开发过程中，严格遵循“**AI 辅助、人脑主导、逐行人工审查**”的原则：

1. **AI 辅助范围**：主要用于基础配置模板生成、重复性 DTO/VO 样板编写、Mermaid 设计图初稿与文档结构整理。
2. **人工主导的关键审查与重构**：
   - **架构纠偏**：人工代码审查发现 `SpringConfig` 与 `SpringMvcConfig` 存在 `com.petcare.common` 父子容器重复扫描问题，手动收窄扫描范围消除隐患；
   - **安全增强**：对照课程评分标准，人工将原本耦合在拦截器中的 `@RequireRole` 权限校验重构为独立 Spring AOP 切面 `RequireRoleAspect`，补齐 `/api/auth/logout` 服务端黑名单失效机制与管理员防自我降级逻辑；
   - **审计落库与事务隔离**：将原本仅打印控制台的 `@AuditLog` 升级为 `AuditLogPersistencePort` 端口解耦 + `REQUIRES_NEW` 独立事务落库，并增加异常降级机制确保不影响其他模块单测；
   - **跨模块协作排错**：在多人合并 PR 过程中，人工定位并解决了模块 D 支付回调的 `UnexpectedRollbackException` 事务传播问题，严格执行“禁止直合 `main`、必须 PR 审查”的团队协作规范。
3. **后续持续优化方向**：进一步引入 MyBatis-Plus `MetaObjectHandler` 字段自动填充、`@TableLogic` 统一逻辑删除与 `OptimisticLockerInnerInterceptor` 插件，并补充 ApiFox 接口测试集合导出与 `EXPLAIN` SQL 性能压测数据。
