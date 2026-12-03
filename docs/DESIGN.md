# PetCare 智慧宠物医院综合诊疗与服务平台 详细设计说明书（v1.0 冻结版）

| 文档属性 | 内容 |
| --- | --- |
| **项目代号** | `petcare-ssm` |
| **架构模式** | 前后端分离架构（后端纯 SSM 提供 RESTful JSON API，前端通过 HTTP/JSON 交互） |
| **团队分工** | 4 人并行开发（成员 A / B / C / D 各负责 1 个核心业务模块，每模块 4 张强关联表，共 16 张表） |
| **文档状态** | **基线冻结（Frozen）**——库表结构、状态枚举、错误码、跨模块 Service 接口及 REST URL 一经确认不得私自变更 |

---

## 一、系统架构与工程规范

### 1.1 技术栈与版本锁定

全员本地环境与 Maven 依赖严格统一以下版本（对齐 `emp-mis` 同款纯注解 SSM 环境），避免出现依赖冲突或 Servlet/Jakarta 包名不兼容问题：

| 层级 | 选型 | 锁定版本 | 说明 |
| --- | --- | --- | --- |
| **JDK** | OpenJDK / Oracle JDK | `11`（编译目标 `11`，支持 JDK 11/17 构建） | `<maven.compiler.release>11</maven.compiler.release>`，UTF-8 编码 |
| **Web 容器** | Apache Tomcat | `9.0.x` | `javax.servlet-api 4.0.1`（`provided`），使用 `javax.servlet.*` 命名空间 |
| **核心框架** | Spring Framework | `5.3.39` | `spring-framework-bom` 统一管理（`spring-webmvc`、`spring-jdbc`、`spring-aspects`） |
| **Web 框架** | Spring MVC | `5.3.39` | 纯 Java Config（`WebInitializer` + `SpringMvcConfig`），无 `web.xml` |
| **持久层与分页** | MyBatis-Plus | `3.5.3.1` | 兼容原生 MyBatis XML 映射与 `BaseMapper`，内置 `PaginationInnerInterceptor` 物理分页 |
| **数据库与连接池** | MySQL + Alibaba Druid | `8.0.33` / `1.2.20` | `mysql-connector-j 8.0.33` + `druid 1.2.20` |
| **JSON 与校验** | Jackson + Hibernate Validator | `2.15.3` / `6.2.5.Final` | `jackson-bom 2.15.3`（`jackson-databind` + `jackson-datatype-jsr310`）+ `javax.el 3.0.1-b12` |
| **认证与加密** | JJWT + jBCrypt | `0.11.5` / `0.4` | 无状态 JWT 鉴权、密码 BCrypt 加盐哈希 |
| **日志框架** | Log4j | `1.2.17` | `log4j.properties` + MyBatis `Log4jImpl` 控制台 SQL 输出 |

### 1.2 角色与权限矩阵

系统固化 4 类基础角色（存储于 `sys_role` 表），所有接口通过 `AuthInterceptor` 完成 JWT 鉴权，并通过 `@RequireRole` 自定义注解结合 Spring AOP 切面（`RequireRoleAspect`）强制执行细粒度角色校验：

| 角色编码 | 角色名称 | 核心职责与权限边界 |
| --- | --- | --- |
| `OWNER` | 宠主 | 注册登录与退出、维护本人名下宠物档案、查看免疫预警、在线挂号与退号、查看病历处方、预约寄养与查看每日照护日志、评价寄养服务、查看并支付本人账单 |
| `DOCTOR` | 执业兽医 | 查看本人排班与待诊队列、叫号接诊、录入电子病历与处方（自动触发扣库与生单）、录入宠物免疫接种记录、查看药品库存 |
| `STAFF` | 前台 / 护工 | 管理医生排班、维护寄养笼位状态、办理寄养入住与退房、发布每日寄养照护日志与照片、回复评价、办理药品出入库、代客线下收银核销 |
| `ADMIN` | 系统管理员 | 拥有全部业务与后台管理权限，负责员工账号创建、角色分配、账号启停与批量启停、后台系统数据总览看板与批量维护、操作审计日志查询及全院营收库存统计报表 |

### 1.3 分层调用红线与四人分包结构

为彻底杜绝四人协作时的 Git 合并冲突与循环依赖，全项目强制执行以下三条铁律：

1. **按业务模块垂直分包**：每人仅在自己负责的子包（`user` / `clinic` / `boarding` / `finance`）及对应的 `resources/mapper/<模块>/` 下编写代码。
2. **跨模块严禁跨调 Mapper**：模块 B 需要扣减库存或生成账单时，只能注入模块 D 暴露的 `Service` 接口，严禁直接注入 `InventoryItemMapper` 或 `BillOrderMapper`。
3. **公共包变更需同步评审**：`common` 包由队长在第 1 天搭建完成并推送至 `main` 分支，后续非必要不改动。

```text
petcare-ssm/
├── pom.xml
└── src/main/
    ├── java/com/petcare/
    │   ├── config/                          # 【纯 Java 配置 - 对齐 emp-mis】
    │   │   ├── SpringConfig.java            # 根容器（Druid数据源、MyBatis-Plus、事务管理器、MapperScan）
    │   │   ├── SpringMvcConfig.java         # MVC子容器（Controller/AOP扫描、CORS、Jackson、拦截器）
    │   │   └── WebInitializer.java          # Servlet 3.0+ 无 web.xml 初始化器（UTF-8 Filter + Multipart）
    │   ├── common/                          # 【公共骨架 - 冻结】
    │   │   ├── annotation/                  # @RequireRole, @AuditLog
    │   │   ├── aop/                         # AuditLogAspect (环绕通知记录写操作日志与耗时)
    │   │   ├── constant/                    # RoleCode, BizCode, 状态枚举类
    │   │   ├── context/                     # UserContext (ThreadLocal 存放当前登录用户信息)
    │   │   ├── exception/                   # BizException, GlobalExceptionHandler
    │   │   ├── interceptor/                 # AuthInterceptor (JWT 解析 + 角色鉴权)
    │   │   ├── result/                      # Result<T>, PageResult<T>
    │   │   └── util/                        # JwtUtil, PasswordUtil, OrderNoUtil, FileUploadUtil
    │   ├── user/                            # 【成员 A：用户权限与宠物档案】
    │   │   ├── controller/                  # AuthController, UserController, PetController, VaccineController
    │   │   ├── service/                     # AuthService, UserService, PetService, VaccineService (+ impl/)
    │   │   ├── mapper/                      # SysRoleMapper, SysUserMapper, PetProfileMapper, PetVaccineRecordMapper
    │   │   └── model/                       # entity/, dto/, vo/
    │   ├── clinic/                          # 【成员 B：在线挂号与门诊诊疗】
    │   │   ├── controller/                  # ScheduleController, AppointmentController, MedicalRecordController
    │   │   ├── service/                     # ScheduleService, AppointmentService, MedicalRecordService (+ impl/)
    │   │   ├── mapper/                      # DoctorScheduleMapper, ClinicAppointmentMapper, MedicalRecordMapper, PrescriptionItemMapper
    │   │   └── model/                       # entity/, dto/, vo/
    │   ├── boarding/                        # 【成员 C：宠物寄养与照护服务】
    │   │   ├── controller/                  # CageController, BoardingOrderController, CareLogController, ReviewController
    │   │   ├── service/                     # CageService, BoardingOrderService, CareLogService, ReviewService (+ impl/)
    │   │   ├── mapper/                      # BoardingCageMapper, BoardingOrderMapper, BoardingCareLogMapper, ServiceReviewMapper
    │   │   └── model/                       # entity/, dto/, vo/
    │   └── finance/                         # 【成员 D：药品库存与财务结算】
    │       ├── controller/                  # InventoryController, StockLogController, BillController, ReportController
    │       ├── service/                     # InventoryService, BillService, ReportService (+ impl/)
    │       ├── mapper/                      # InventoryItemMapper, StockLogMapper, BillOrderMapper, BillDetailMapper
    │       └── model/                       # entity/, dto/, vo/
    ├── resources/
    │   ├── jdbc.properties                    # 数据库连接配置（支持环境变量占位符）
    │   ├── log4j.properties                   # Log4j 日志输出配置
    │   └── mapper/
    │       ├── user/                        # 成员 A 专用 Mapper XML
    │       ├── clinic/                      # 成员 B 专用 Mapper XML
    │       ├── boarding/                    # 成员 C 专用 Mapper XML
    │       └── finance/                     # 成员 D 专用 Mapper XML
    └── sql/                                 # 数据库初始化脚本（pom.xml 打包为 classpath:sql）

```

---

## 二、全局公共契约（接口与数据标准）

### 2.1 统一响应体与分页结构

所有接口统一返回 HTTP 状态码 `200`（系统级未捕获异常除外），业务成败以 JSON 中的 `code` 字段判定：

```json
// 成功响应示例
{
  "code": 200,
  "message": "success",
  "data": { ... },
  "timestamp": 1764720000000
}

// 分页响应 data 字段结构（PageResult<T>）
{
  "total": 42,
  "pageNum": 1,
  "pageSize": 10,
  "list": [ ... ]
}

```

### 2.2 全局业务错误码分段表

各模块抛出 `new BizException(code, message)` 时，严格使用各自号段：

| 号段 | 归属 | 预定义核心错误码 |
| --- | --- | --- |
| `200` | 全局成功 | `200`: 操作成功 |
| `10000–19999` | 公共与鉴权 | `10001`: 参数校验失败；`10002`: 未登录或 Token 已过期；`10003`: 无权限访问该接口；`10004`: 资源不存在；`10005`: 并发冲突请重试；`19999`: 系统内部异常 |
| `20000–29999` | 成员 A（用户档案） | `20001`: 账号或密码错误；`20002`: 账号已被禁用；`20003`: 用户名或手机号已注册；`20004`: 非本人名下宠物，禁止越权操作；`20005`: 角色不存在 |
| `30000–39999` | 成员 B（挂号诊疗） | `30001`: 该医生此时段排班已存在；`30002`: 剩余号源不足；`30003`: 预约状态不允许取消或接诊；`30004`: 该预约已生成病历，禁止重复提交；`30005`: 仅允许接诊本人排班下的预约 |
| `40000–49999` | 成员 C（寄养照护） | `40001`: 入住/离店日期非法；`40002`: 该笼位在所选日期段已被占用或不可用；`40003`: 寄养订单状态不允许当前操作；`40004`: 仅已完成退房的订单可发表评价；`40005`: 该订单已评价，禁止重复评价 |
| `50000–59999` | 成员 D（库存财务） | `50001`: SKU 编码已存在；`50002`: 药品库存不足；`50003`: 药品已下架，无法开具处方；`50004`: 账单已支付或已取消，禁止重复支付；`50005`: 该业务单据已生成账单（幂等拦截） |

### 2.3 认证鉴权与操作日志切面规范

* **无状态 JWT 鉴权与退出黑名单**：
* 登录成功后，后端签发 JWT（有效期 24 小时），Payload 包含 `userId`、`username`、`roleCode`。
* 前端每次请求在 Header 中携带 `Authorization: Bearer <token>`；主动退出登录（`POST /api/auth/logout`）时将当前 Token 写入 `TokenBlacklist` 直至自然过期。
* `AuthInterceptor` 放行 `/api/auth/login`、`/api/auth/register` 及静态上传资源 `/uploads/**`；其余接口校验黑名单并解析 Token 将用户信息存入 `UserContext`（`ThreadLocal`），请求结束在 `afterCompletion` 中务必调用 `UserContext.clear()` 防止 Tomcat 线程池内存泄漏。
* **Spring AOP 权限校验与审计日志**：
* 若 Controller 类或方法标注 `@RequireRole({"DOCTOR", "ADMIN"})`，由 `RequireRoleAspect`（`@Order(2)`）在方法执行前比对当前用户 `roleCode`，不匹配则直接抛出 `10003`。
* 在所有写操作 Controller 方法上标注 `@AuditLog(module = "CLINIC", action = "开具电子病历与处方")`，由 `AuditLogAspect`（`@Order(1)`）环绕采集操作人 `userId`、角色、请求方法与 URI、耗时（ms）、执行状态（成功/异常信息），同步输出 Log4j 并通过独立事务持久化至 `sys_audit_log` 表。



### 2.4 全系统核心枚举与状态机冻结表

所有涉及状态流转的字段统一使用 `TINYINT` 编码，严禁在代码中硬编码魔法数字，必须使用 `common.constant` 中的枚举常量：

| 业务实体 | 字段名 | 枚举值定义 | 合法状态流转规则 |
| --- | --- | --- | --- |
| **用户账号** | `sys_user.status` | `0` 禁用 / `1` 正常 | `1 ↔ 0`（管理员操作） |
| **宠物性别** | `pet_profile.gender` | `0` 未知 / `1` 公 / `2` 母 | 基础属性 |
| **免疫类型** | `pet_vaccine_record.vaccine_type` | `1` 核心疫苗 / `2` 狂犬疫苗 / `3` 体内驱虫 / `4` 体外驱虫 | 基础属性 |
| **排班时段** | `doctor_schedule.time_slot` | `1` 上午(08:30-12:00) / `2` 下午(13:30-17:30) / `3` 急诊夜班(18:00-21:00) | 基础属性 |
| **排班状态** | `doctor_schedule.status` | `0` 停诊 / `1` 可预约 | `1 ↔ 0`（已有待就诊预约时需先处理或禁止直接删除） |
| **门诊预约** | `clinic_appointment.status` | `0` 待就诊 / `1` 就诊中 / `2` 已完成 / `3` 已取消 / `4` 已爽约 | `0 → 1 → 2`；`0 → 3`（退号返还号源）；`0 → 4`（过号） |
| **笼位房型** | `boarding_cage.room_type` | `1` 猫咪标准间 / `2` 猫咪豪华别墅 / `3` 犬类标准间 / `4` 大型犬独立间 / `5` 医疗隔离间 | 基础属性 |
| **笼位状态** | `boarding_cage.status` | `0` 停用维修 / `1` 可用 / `2` 入住中 / `3` 待消毒 | `1 → 2`（办理入住）；`2 → 3`（办理退房）；`3 → 1`（消毒完成）；`1 ↔ 0` |
| **寄养订单** | `boarding_order.status` | `0` 已预约待入住 / `1` 寄养中 / `2` 已退房待结算 / `3` 已完成 / `4` 已取消 | `0 → 1 → 2 → 3`（退房生成账单，支付完成后置为 `3`）；`0 → 4`（入住前取消） |
| **照护状态** | `boarding_care_log.appetite_status` / `stool_status` | `1` 正常 / `2` 偏少或偏软 / `3` 异常需关注 | 基础属性 |
| **库存分类** | `inventory_item.category` | `1` 处方药 / `2` 疫苗驱虫 / `3` 医疗耗材 / `4` 寄养食品与洗护 | 基础属性 |
| **库存流水** | `stock_log.change_type` | `1` 采购入库 / `2` 处方出库 / `3` 盘盈调增 / `4` 盘亏或报损调减 / `5` 退药回库 | `1/3/5` 为正数；`2/4` 为负数 |
| **账单来源** | `bill_order.biz_type` | `1` 门诊诊疗（关联 `medical_record.emr_id`） / `2` 宠物寄养（关联 `boarding_order.order_id`） | 生成后不可变 |
| **账单状态** | `bill_order.pay_status` | `0` 待支付 / `1` 已支付 / `2` 已作废 | `0 → 1`（支付核销）；`0 → 2`（仅管理员作废） |
| **支付方式** | `bill_order.pay_method` | `0` 未支付 / `1` 微信 / `2` 支付宝 / `3` 现金 / `4` 刷卡 | 支付时写入 |

---

## 三、数据库物理设计（16 张核心表冻结版）

### 3.1 统一建表规范

* **字符集与引擎**：统一使用 `InnoDB` 引擎、`utf8mb4` 字符集与 `utf8mb4_0900_ai_ci` 排序规则。
* **主键与金额**：主键统一使用 `BIGINT UNSIGNED AUTO_INCREMENT`；金额与单价统一使用 `DECIMAL(10, 2)`；体重使用 `DECIMAL(5, 2)`。
* **历史快照与逻辑删除**：基础档案表（`pet_profile`、`boarding_cage`、`inventory_item`）使用 `is_deleted` 逻辑删除，禁止物理删除以免破坏历史病历与账单外键；交易表（`prescription_item`、`boarding_order`、`bill_detail`）冗余保存成交时的名称或单价快照，确保后续调价不影响历史对账。
* **时间审计**：除流水明细类不可变表外，均包含 `created_at` 与 `updated_at` 字段。

### 3.2 模块归属与表关系总览

| 所属模块 | 负责人 | 包含数据表（每模块 4 张） | 模块内核心关联链路 | 跨模块外键引用 |
| --- | --- | --- | --- | --- |
| **模块 A：用户权限与宠物档案** | 成员 A | `sys_role`、`sys_user`、`pet_profile`、`pet_vaccine_record` | `sys_role` (1:N) `sys_user` (1:N) `pet_profile` (1:N) `pet_vaccine_record` | 无（基础支撑模块） |
| **模块 B：在线挂号与门诊诊疗** | 成员 B | `doctor_schedule`、`clinic_appointment`、`medical_record`、`prescription_item` | `doctor_schedule` (1:N) `clinic_appointment` (1:1) `medical_record` (1:N) `prescription_item` | 引用模块 A `sys_user`、`pet_profile`；引用模块 D `inventory_item` |
| **模块 C：宠物寄养与照护服务** | 成员 C | `boarding_cage`、`boarding_order`、`boarding_care_log`、`service_review` | `boarding_cage` (1:N) `boarding_order` (1:N) `boarding_care_log`；`boarding_order` (1:1) `service_review` | 引用模块 A `sys_user`、`pet_profile` |
| **模块 D：药品库存与财务结算** | 成员 D | `inventory_item`、`stock_log`、`bill_order`、`bill_detail` | `inventory_item` (1:N) `stock_log`；`bill_order` (1:N) `bill_detail` (N:1) `inventory_item` | 引用模块 A `sys_user` |

### 3.3 完整 MySQL 8.0 冻结版建表脚本（按外键拓扑排序，可直接一键执行）

```sql
CREATE DATABASE IF NOT EXISTS petcare_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE petcare_db;

-- ============================================================================
-- 模块 A：用户权限与宠物档案（成员 A）
-- ============================================================================

-- 1. 角色表
CREATE TABLE sys_role (
    role_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色主键ID',
    role_code   VARCHAR(32)     NOT NULL COMMENT '角色编码: ADMIN/DOCTOR/STAFF/OWNER',
    role_name   VARCHAR(64)     NOT NULL COMMENT '角色中文名',
    description VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '角色说明',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- 2. 用户表（宠主、医生、前台护工、管理员统一管理）
CREATE TABLE sys_user (
    user_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    role_id       BIGINT UNSIGNED NOT NULL COMMENT '所属角色ID',
    username      VARCHAR(64)     NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt加密密码',
    real_name     VARCHAR(64)     NOT NULL COMMENT '真实姓名',
    phone         VARCHAR(20)     NOT NULL COMMENT '手机号',
    avatar_url    VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '头像相对路径',
    specialty     VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '医生擅长科室/职称（非医生为空）',
    status        TINYINT         NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone),
    KEY idx_role_status (role_id, status),
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 3. 宠物档案表
CREATE TABLE pet_profile (
    pet_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '宠物主键ID',
    owner_id     BIGINT UNSIGNED NOT NULL COMMENT '所属宠主用户ID',
    pet_name     VARCHAR(64)     NOT NULL COMMENT '宠物昵称',
    species      VARCHAR(32)     NOT NULL COMMENT '物种: 猫/狗/异宠',
    breed        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '品种（如布偶猫、柯基）',
    gender       TINYINT         NOT NULL DEFAULT 0 COMMENT '性别: 0未知 1公 2母',
    birth_date   DATE            NULL COMMENT '出生日期',
    weight_kg    DECIMAL(5, 2)   NOT NULL DEFAULT 0.00 COMMENT '体重(kg)',
    is_neutered  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否绝育: 0否 1是',
    allergy_note VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '过敏史与既往病史备注',
    photo_url    VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '宠物照片路径',
    is_deleted   TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (pet_id),
    KEY idx_owner_deleted (owner_id, is_deleted),
    CONSTRAINT fk_pet_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案表';

-- 4. 免疫与驱虫记录表
CREATE TABLE pet_vaccine_record (
    record_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
    pet_id          BIGINT UNSIGNED NOT NULL COMMENT '关联宠物ID',
    vaccine_name    VARCHAR(100)    NOT NULL COMMENT '疫苗或驱虫药名称',
    vaccine_type    TINYINT         NOT NULL COMMENT '类型: 1核心疫苗 2狂犬疫苗 3体内驱虫 4体外驱虫',
    vaccinated_date DATE            NOT NULL COMMENT '实际接种/驱虫日期',
    next_due_date   DATE            NOT NULL COMMENT '下次到期提醒日期',
    batch_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '疫苗批号',
    operator_id     BIGINT UNSIGNED NOT NULL COMMENT '操作医生/工作人员ID',
    remark          VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '不良反应或备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (record_id),
    KEY idx_pet_next_due (pet_id, next_due_date),
    KEY idx_next_due (next_due_date),
    CONSTRAINT fk_vaccine_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_vaccine_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物免疫与驱虫记录表';

-- ============================================================================
-- 模块 D（前置建表）：药品与耗材基础表（因模块 B 处方表引用其主键）
-- ============================================================================

-- 13. 药品与耗材库存表
CREATE TABLE inventory_item (
    item_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '商品/药品主键ID',
    sku_code          VARCHAR(64)     NOT NULL COMMENT '唯一SKU编码',
    item_name         VARCHAR(128)    NOT NULL COMMENT '品名',
    category          TINYINT         NOT NULL COMMENT '分类: 1处方药 2疫苗驱虫 3医疗耗材 4寄养食品洗护',
    spec              VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '规格（如 100mg*12片/盒）',
    unit              VARCHAR(16)     NOT NULL COMMENT '计量单位（盒/支/瓶/袋）',
    unit_price        DECIMAL(10, 2)  NOT NULL COMMENT '当前零售单价(元)',
    stock_qty         INT             NOT NULL DEFAULT 0 COMMENT '当前可用库存数量',
    warning_threshold INT             NOT NULL DEFAULT 10 COMMENT '低库存预警阈值',
    status            TINYINT         NOT NULL DEFAULT 1 COMMENT '上下架状态: 0下架 1上架',
    is_deleted        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    version           INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (item_id),
    UNIQUE KEY uk_sku_code (sku_code),
    KEY idx_category_status (category, status, is_deleted),
    KEY idx_stock_warning (stock_qty, warning_threshold)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品与耗材库存表';

-- 14. 出入库流水表
CREATE TABLE stock_log (
    log_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水主键ID',
    item_id      BIGINT UNSIGNED NOT NULL COMMENT '关联药品ID',
    change_type  TINYINT         NOT NULL COMMENT '类型: 1采购入库 2处方出库 3盘盈调增 4盘亏报损 5退药回库',
    change_qty   INT             NOT NULL COMMENT '变动数量（入库正数，出库负数）',
    before_qty   INT             NOT NULL COMMENT '变动前库存',
    after_qty    INT             NOT NULL COMMENT '变动后库存',
    ref_biz_type VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '关联业务类型: PURCHASE/EMR/ADJUST',
    ref_biz_id   BIGINT UNSIGNED NULL COMMENT '关联业务单ID（如 emr_id）',
    operator_id  BIGINT UNSIGNED NOT NULL COMMENT '操作人ID',
    remark       VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '变动原因备注',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (log_id),
    KEY idx_item_time (item_id, created_at),
    KEY idx_ref_biz (ref_biz_type, ref_biz_id),
    CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id),
    CONSTRAINT fk_stock_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品出入库流水表';

-- ============================================================================
-- 模块 B：在线挂号与门诊诊疗（成员 B）
-- ============================================================================

-- 5. 医生排班表
CREATE TABLE doctor_schedule (
    schedule_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '排班主键ID',
    doctor_id       BIGINT UNSIGNED NOT NULL COMMENT '坐诊医生用户ID',
    work_date       DATE            NOT NULL COMMENT '坐诊日期',
    time_slot       TINYINT         NOT NULL COMMENT '时段: 1上午 2下午 3急诊夜班',
    consult_fee     DECIMAL(10, 2)  NOT NULL DEFAULT 30.00 COMMENT '挂号诊疗费(元)',
    total_quota     INT             NOT NULL COMMENT '总号源数',
    remaining_quota INT             NOT NULL COMMENT '剩余可用号源数',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态: 0停诊 1可预约',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (schedule_id),
    UNIQUE KEY uk_doctor_date_slot (doctor_id, work_date, time_slot),
    KEY idx_work_date_status (work_date, status),
    CONSTRAINT fk_schedule_doctor FOREIGN KEY (doctor_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生坐诊排班表';

-- 6. 门诊挂号预约表
CREATE TABLE clinic_appointment (
    appt_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预约主键ID',
    appt_no         VARCHAR(32)     NOT NULL COMMENT '业务挂号单号（如 AP202612030001）',
    schedule_id     BIGINT UNSIGNED NOT NULL COMMENT '关联排班ID',
    pet_id          BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID',
    owner_id        BIGINT UNSIGNED NOT NULL COMMENT '预约宠主ID',
    chief_complaint VARCHAR(500)    NOT NULL COMMENT '主诉症状描述',
    status          TINYINT         NOT NULL DEFAULT 0 COMMENT '状态: 0待就诊 1就诊中 2已完成 3已取消 4已爽约',
    cancel_reason   VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '取消原因',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '挂号时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (appt_id),
    UNIQUE KEY uk_appt_no (appt_no),
    KEY idx_schedule_status (schedule_id, status),
    KEY idx_owner_created (owner_id, created_at),
    KEY idx_pet_id (pet_id),
    CONSTRAINT fk_appt_schedule FOREIGN KEY (schedule_id) REFERENCES doctor_schedule (schedule_id),
    CONSTRAINT fk_appt_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_appt_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊挂号预约表';

-- 7. 电子病历表（与预约单 1:1 关联）
CREATE TABLE medical_record (
    emr_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '电子病历主键ID',
    appt_id        BIGINT UNSIGNED NOT NULL COMMENT '关联挂号预约ID（唯一）',
    pet_id         BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID（冗余便于按宠检索历史病历）',
    doctor_id      BIGINT UNSIGNED NOT NULL COMMENT '接诊医生ID',
    diagnosis      TEXT            NOT NULL COMMENT '临床诊断结论',
    treatment_plan TEXT            NOT NULL COMMENT '处置与治疗方案',
    doctor_advice  VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '居家护理医嘱',
    visit_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '实际接诊完成时间',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (emr_id),
    UNIQUE KEY uk_appt_id (appt_id),
    KEY idx_pet_visit (pet_id, visit_time),
    KEY idx_doctor_visit (doctor_id, visit_time),
    CONSTRAINT fk_emr_appt FOREIGN KEY (appt_id) REFERENCES clinic_appointment (appt_id),
    CONSTRAINT fk_emr_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_emr_doctor FOREIGN KEY (doctor_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊电子病历表';

-- 8. 处方明细表（与电子病历 1:N 关联）
CREATE TABLE prescription_item (
    presc_id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '处方明细主键ID',
    emr_id              BIGINT UNSIGNED NOT NULL COMMENT '所属电子病历ID',
    item_id             BIGINT UNSIGNED NOT NULL COMMENT '关联药品/耗材ID',
    item_name_snapshot  VARCHAR(128)    NOT NULL COMMENT '开药时品名快照',
    unit_price_snapshot DECIMAL(10, 2)  NOT NULL COMMENT '开药时单价快照(元)',
    quantity            INT             NOT NULL COMMENT '开具数量（必须大于0）',
    dosage_instruction  VARCHAR(255)    NOT NULL COMMENT '用法用量说明（如每日2次，每次半片）',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (presc_id),
    KEY idx_emr_id (emr_id),
    KEY idx_item_id (item_id),
    CONSTRAINT fk_presc_emr FOREIGN KEY (emr_id) REFERENCES medical_record (emr_id),
    CONSTRAINT fk_presc_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历处方明细表';

-- ============================================================================
-- 模块 C：宠物寄养与照护服务（成员 C）
-- ============================================================================

-- 9. 寄养笼位表
CREATE TABLE boarding_cage (
    cage_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '笼位主键ID',
    cage_code        VARCHAR(32)     NOT NULL COMMENT '笼位编号（如 CAT-A01）',
    room_type        TINYINT         NOT NULL COMMENT '房型: 1猫标间 2猫别墅 3犬标间 4大型犬独立间 5医疗隔离间',
    suitable_species VARCHAR(32)     NOT NULL COMMENT '适用物种: 猫/狗/通用',
    daily_price      DECIMAL(10, 2)  NOT NULL COMMENT '每日寄养单价(元)',
    status           TINYINT         NOT NULL DEFAULT 1 COMMENT '当前物理状态: 0停用维修 1可用 2入住中 3待消毒',
    description      VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '笼位设施与尺寸描述',
    is_deleted       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (cage_id),
    UNIQUE KEY uk_cage_code (cage_code),
    KEY idx_room_status (room_type, status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养笼位表';

-- 10. 寄养订单表
CREATE TABLE boarding_order (
    order_id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '寄养订单主键ID',
    order_no             VARCHAR(32)     NOT NULL COMMENT '寄养订单编号（如 BD202612030001）',
    cage_id              BIGINT UNSIGNED NOT NULL COMMENT '分配笼位ID',
    pet_id               BIGINT UNSIGNED NOT NULL COMMENT '入住宠物ID',
    owner_id             BIGINT UNSIGNED NOT NULL COMMENT '下单宠主ID',
    check_in_date        DATE            NOT NULL COMMENT '计划入住日期（含）',
    check_out_date       DATE            NOT NULL COMMENT '计划离店日期（不含，按晚计费）',
    actual_checkout_date DATE            NULL COMMENT '实际退房日期',
    daily_price_snapshot DECIMAL(10, 2)  NOT NULL COMMENT '下单时日单价快照(元)',
    estimated_amount     DECIMAL(10, 2)  NOT NULL COMMENT '预估总金额(元)',
    actual_amount        DECIMAL(10, 2)  NULL COMMENT '退房实际结算金额(元)',
    status               TINYINT         NOT NULL DEFAULT 0 COMMENT '状态: 0待入住 1寄养中 2待结算 3已完成 4已取消',
    special_note         VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '饮食习惯与特殊照护叮嘱',
    created_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    updated_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (order_id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_cage_dates_status (cage_id, status, check_in_date, check_out_date),
    KEY idx_owner_status (owner_id, status),
    KEY idx_pet_id (pet_id),
    CONSTRAINT fk_boarding_cage FOREIGN KEY (cage_id) REFERENCES boarding_cage (cage_id),
    CONSTRAINT fk_boarding_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_boarding_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物寄养订单表';

-- 11. 每日照护日志表
CREATE TABLE boarding_care_log (
    log_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志主键ID',
    order_id        BIGINT UNSIGNED NOT NULL COMMENT '所属寄养订单ID',
    caretaker_id    BIGINT UNSIGNED NOT NULL COMMENT '打卡护工用户ID',
    log_date        DATE            NOT NULL COMMENT '照护记录日期',
    appetite_status TINYINT         NOT NULL DEFAULT 1 COMMENT '进食状态: 1正常 2偏少 3异常',
    stool_status    TINYINT         NOT NULL DEFAULT 1 COMMENT '排便状态: 1正常 2偏软 3异常',
    activity_note   VARCHAR(500)    NOT NULL COMMENT '精神状态、喂食与遛弯记录',
    photo_url       VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '现场照片相对路径',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (log_id),
    KEY idx_order_date (order_id, log_date),
    CONSTRAINT fk_care_order FOREIGN KEY (order_id) REFERENCES boarding_order (order_id),
    CONSTRAINT fk_care_staff FOREIGN KEY (caretaker_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养每日照护日志表';

-- 12. 寄养服务评价表（与寄养订单 1:1 关联）
CREATE TABLE service_review (
    review_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评价主键ID',
    order_id      BIGINT UNSIGNED NOT NULL COMMENT '关联寄养订单ID（唯一）',
    owner_id      BIGINT UNSIGNED NOT NULL COMMENT '评价人（宠主）ID',
    rating        TINYINT         NOT NULL COMMENT '星级评分: 1~5分',
    content       VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '评价正文',
    reply_content VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '院方客服回复内容',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (review_id),
    UNIQUE KEY uk_review_order (order_id),
    KEY idx_rating (rating),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES boarding_order (order_id),
    CONSTRAINT fk_review_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养服务评价表';

-- ============================================================================
-- 模块 D（账单结算部分）：统一账单与明细（成员 D）
-- ============================================================================

-- 15. 统一财务账单表
CREATE TABLE bill_order (
    bill_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账单主键ID',
    bill_no      VARCHAR(32)     NOT NULL COMMENT '账单编号（如 BL202612030001）',
    owner_id     BIGINT UNSIGNED NOT NULL COMMENT '付款宠主ID',
    biz_type     TINYINT         NOT NULL COMMENT '业务来源: 1门诊诊疗 2宠物寄养',
    biz_id       BIGINT UNSIGNED NOT NULL COMMENT '来源业务主键ID（emr_id 或 boarding_order.order_id）',
    total_amount DECIMAL(10, 2)  NOT NULL COMMENT '账单应付总金额(元)',
    pay_status   TINYINT         NOT NULL DEFAULT 0 COMMENT '支付状态: 0待支付 1已支付 2已作废',
    pay_method   TINYINT         NOT NULL DEFAULT 0 COMMENT '支付方式: 0未付 1微信 2支付宝 3现金 4刷卡',
    paid_at      DATETIME        NULL COMMENT '支付完成时间',
    operator_id  BIGINT UNSIGNED NULL COMMENT '收银操作人ID（宠主线上自付时同owner_id）',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生单时间',
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (bill_id),
    UNIQUE KEY uk_bill_no (bill_no),
    UNIQUE KEY uk_biz_source (biz_type, biz_id),
    KEY idx_owner_status (owner_id, pay_status),
    KEY idx_paid_at (pay_status, paid_at),
    CONSTRAINT fk_bill_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id),
    CONSTRAINT fk_bill_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一财务账单表';

-- 16. 账单费用明细表
CREATE TABLE bill_detail (
    detail_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '明细主键ID',
    bill_id         BIGINT UNSIGNED NOT NULL COMMENT '所属账单ID',
    item_id         BIGINT UNSIGNED NULL COMMENT '关联药品/耗材ID（挂号费、寄养房费时为NULL）',
    fee_name        VARCHAR(128)    NOT NULL COMMENT '费用项名称（如门诊诊疗费、阿莫西林、猫别墅寄养）',
    unit_price      DECIMAL(10, 2)  NOT NULL COMMENT '单价(元)',
    quantity        INT             NOT NULL COMMENT '数量或天数',
    subtotal_amount DECIMAL(10, 2)  NOT NULL COMMENT '小计金额(unit_price * quantity)',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (detail_id),
    KEY idx_bill_id (bill_id),
    KEY idx_item_id (item_id),
    CONSTRAINT fk_detail_bill FOREIGN KEY (bill_id) REFERENCES bill_order (bill_id),
    CONSTRAINT fk_detail_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单费用明细表';

-- ============================================================================
-- 必选初始化种子数据（冻结固定 role_id 1~4）
-- ============================================================================
INSERT INTO sys_role (role_id, role_code, role_name, description) VALUES
(1, 'ADMIN',  '系统管理员', '全院最高管理权限与营收报表'),
(2, 'DOCTOR', '执业兽医',   '门诊接诊、病历处方、免疫接种'),
(3, 'STAFF',  '前台与护工', '排班、寄养笼位与照护打卡、库存出入库与收银'),
(4, 'OWNER',  '注册宠主',   '宠物建档、在线挂号、寄养预约、账单支付与评价');

```

---

## 四、核心业务流程、事务边界与并发控制

以下 5 条核心链路涉及多表写入与并发竞争，开发时必须严格遵循本节规定的事务边界与 SQL 原子写法。

### 4.1 在线挂号与退号（防号源超卖）

* **事务注解**：`@Transactional(rollbackFor = Exception.class)`（加在 `AppointmentServiceImpl.createAppointment`）
* **执行步骤**：
1. 校验 `petId` 属于当前登录的 `ownerId`（调用成员 A `PetService.verifyOwnership`）。
2. 执行原子扣减号源 SQL（严禁先查出剩余数再在 Java 里减 1 后更新）：
```sql
UPDATE doctor_schedule
SET remaining_quota = remaining_quota - 1, version = version + 1
WHERE schedule_id = #{scheduleId}
  AND status = 1
  AND remaining_quota > 0;

```


3. 若上述 `UPDATE` 返回影响行数等于 `0`，直接抛出 `BizException(30002, "剩余号源不足或排班已停诊")`。
4. 插入 `clinic_appointment` 记录（状态 `0` 待就诊，单号 `AP` 开头）。


* **退号逻辑**（`cancelAppointment`）：仅允许状态为 `0`（待就诊）的预约取消。事务内先使用条件更新 `WHERE appt_id = #{apptId} AND status = 0` 将预约置为 `3`（已取消），影响行数为 1 后再对 `doctor_schedule.remaining_quota` 执行 `+ 1`，防止并发重复退号导致号源膨胀。

### 4.2 门诊接诊、开处方、扣库存与自动生单（跨模块核心事务）

此链路横跨 **模块 B 与模块 D**，是整个系统最重要的事务场景，由 `MedicalRecordServiceImpl.submitMedicalRecord` 统一控制事务边界：

1. **前置校验**：查询 `clinic_appointment`，校验预约归属当前登录医生、状态为 `1`（就诊中），且未生成过病历。
2. **写入电子病历**：插入 `medical_record` 并获取自增 `emr_id`，同步将 `clinic_appointment.status` 更新为 `2`（已完成）。
3. **校验药品与批量扣库存**（若处方明细非空）：
* 对每条处方项调用成员 D 的 `InventoryService.deductStockForPrescription(itemId, qty, emrId, doctorId)`。
* 成员 D 内部执行原子防超卖 SQL：
```sql
UPDATE inventory_item
SET stock_qty = stock_qty - #{qty}, version = version + 1
WHERE item_id = #{itemId}
  AND status = 1
  AND is_deleted = 0
  AND stock_qty >= #{qty};

```


* 若影响行数为 `0`，成员 D 抛出 `BizException(50002, "药品库存不足或已下架")`，触发整个外层事务回滚（病历与已扣减的前序药品全部撤销）。
* 扣减成功后，成员 D 插入 `stock_log`（`change_type = 2`，`change_qty = -qty`，`ref_biz_type = 'EMR'`，`ref_biz_id = emrId`），并返回该药品最新的 `itemName` 与 `unitPrice` 快照。
* 成员 B 将快照连同用法用量写入 `prescription_item`。


4. **自动生成统一待付账单**：
* 成员 B 组装费用明细列表：第 1 条为“门诊诊疗费”（`itemId = null`，单价取 `doctor_schedule.consult_fee`，数量 `1`），其余为处方药品项。
* 调用成员 D 的 `BillService.createBill(...)`（`bizType = 1`，`bizId = emrId`），一次写入 `bill_order` 与 `bill_detail`。任何环节异常均整体回滚。



### 4.3 寄养预约（日期区间防重叠冲突）

同一笼位在不同日期段可被不同宠物预约，但严禁日期重叠。系统采用 **按晚计费**（例如 `check_in_date = 2026-12-10`，`check_out_date = 2026-12-12`，共住 2 晚，12 日当天离店后新客人 12 日可入住）。

* **事务注解**：`@Transactional(rollbackFor = Exception.class)`
* **并发防撞笼锁机制**：
1. 校验 `check_out_date` 严格晚于 `check_in_date` 且不早于当天；校验宠物归属。
2. 对目标笼位加数据库行级悲观锁，防止两个宠主同时抢订同一笼位的重叠日期：
```sql
SELECT * FROM boarding_cage
WHERE cage_id = #{cageId} AND is_deleted = 0 AND status != 0
FOR UPDATE;

```


3. 在持有行锁期间检测冲突订单（仅检查状态为 `0` 待入住 或 `1` 寄养中 的有效订单）：
```sql
SELECT COUNT(1) FROM boarding_order
WHERE cage_id = #{cageId}
  AND status IN (0, 1)
  AND check_in_date < #{reqCheckOutDate}
  AND check_out_date > #{reqCheckInDate};

```


4. 若冲突数大于 `0`，抛出 `BizException(40002, "该笼位在所选日期段已被预约")`。
5. 计算预估天数 `days = ChronoUnit.DAYS.between(checkInDate, checkOutDate)`，`estimatedAmount = cage.dailyPrice * days`，写入 `boarding_order`（状态 `0`）。



### 4.4 寄养入住、退房与自动生单

* **办理入住**（`checkIn`）：前台核验后在事务内将 `boarding_order.status` 由 `0` 改为 `1`，并将 `boarding_cage.status` 改为 `2`（入住中）。
* **办理退房与结算**（`checkOut`）：
1. 计算实际计费天数：`actualDays = Math.max(1, ChronoUnit.DAYS.between(order.checkInDate, actualCheckoutDate))`（当天入住当天退房按 1 天保底计费）。
2. `actualAmount = order.dailyPriceSnapshot * actualDays`。
3. 更新 `boarding_order`：`actual_checkout_date`、`actual_amount`、`status = 2`（待结算）。
4. 更新 `boarding_cage.status = 3`（待消毒，待护工消毒确认后再恢复为 `1` 可用）。
5. 调用成员 D 的 `BillService.createBill(...)`（`bizType = 2`，`bizId = order.orderId`），费用明细为“宠物寄养费（含笼位编号）”，单价为快照价，数量为 `actualDays`。



### 4.5 账单支付核销与状态回写（防重复支付）

* **事务注解**：`@Transactional(rollbackFor = Exception.class)`（加在 `BillServiceImpl.payBill`）
* **幂等核销 SQL**：
```sql
UPDATE bill_order
SET pay_status = 1, pay_method = #{payMethod}, paid_at = NOW(), operator_id = #{operatorId}
WHERE bill_id = #{billId} AND pay_status = 0;

```


* 若影响行数为 `0`，说明已被支付或作废，抛出 `50004`。
* 若 `bill.bizType == 2`（宠物寄养账单），支付成功后同步调用成员 C 的 `BoardingOrderService.markOrderCompleted(bill.bizId)`，将寄养订单状态由 `2`（待结算）推进至 `3`（已完成），从而解锁宠主评价入口。

---

## 五、跨模块 Java Service 冻结接口契约

为避免成员间反复沟通方法签名，以下跨模块调用接口立即冻结，由提供方实现、调用方直接注入使用：

```java
// ==================== 成员 A 暴露给 B / C / D 调用 ====================
package com.petcare.user.service;

public interface UserFacadeService {
    /** 根据用户ID查询基础信息（脱敏，不含密码），不存在返回 null */
    UserSimpleVO getUserSimpleById(Long userId);

    /** 校验指定宠物是否存在且归属于指定宠主，不通过则直接抛出 BizException(20004) */
    PetSimpleVO verifyPetOwnership(Long petId, Long ownerId);

    /** 校验指定用户是否为状态正常的执业医生，不通过抛出 BizException */
    void verifyActiveDoctor(Long doctorId);
}

// ==================== 成员 C 暴露给 D 调用 ====================
package com.petcare.boarding.service;

public interface BoardingCallbackService {
    /** 寄养账单支付成功后，将寄养订单状态从 2(待结算) 流转至 3(已完成) */
    void markOrderCompleted(Long boardingOrderId);
}

// ==================== 成员 D 暴露给 B / C 调用 ====================
package com.petcare.finance.service;

public interface InventoryFacadeService {
    /**
     * 处方原子扣减库存并写入 stock_log（必须在调用方事务中运行）
     * @return 扣减后的药品品名与单价快照
     * @throws BizException 库存不足(50002)或已下架(50003)
     */
    ItemSnapshotDTO deductStockForPrescription(Long itemId, Integer quantity, Long emrId, Long operatorId);
}

public interface BillFacadeService {
    /**
     * 统一生成待支付账单及明细（支持门诊与寄养，具备 bizType+bizId 唯一幂等保护）
     * @return 生成的账单ID与账单编号
     */
    BillCreateResultDTO createBill(BillCreateRequest request);
}

```

> **防循环依赖说明**：注意模块依赖方向必须为有向无环图。成员 B 依赖 A 和 D；成员 C 依赖 A 和 D；成员 D 回调成员 C 的 `BoardingCallbackService` 时，只需将 `BoardingCallbackService` 拆分为独立实现类且该实现类**不注入**任何模块 D 的 Service，即可完全避免 Spring 循环依赖。

---

## 六、全系统 RESTful API 接口清单

所有接口统一前缀 `/api`，分页查询统一支持查询参数 `pageNum`（默认 1）与 `pageSize`（默认 10）。

### 6.1 模块 A：用户权限、宠物档案与后台管理（成员 A，17 个接口）

| 编号 | 方法 | URL 路径 | 允许角色 | 功能说明与核心入参 |
| --- | --- | --- | --- | --- |
| A01 | `POST` | `/api/auth/register` | 公开 | 宠主自助注册（`username`, `password`, `realName`, `phone`，固定赋予 `OWNER` 角色） |
| A02 | `POST` | `/api/auth/login` | 公开 | 统一登录，校验 BCrypt 密码，返回 JWT Token 与用户角色信息 |
| A03 | `POST` | `/api/auth/logout` | 全角色 | 退出登录，将当前 JWT 加入服务端黑名单立即失效 |
| A04 | `GET` | `/api/auth/me` | 全角色 | 获取当前登录用户详情与角色权限 |
| A05 | `POST` | `/api/users/staff` | `ADMIN` | 管理员创建员工账号（医生/前台护工，指定 `roleId` 与 `specialty`） |
| A06 | `GET` | `/api/users` | `ADMIN`, `STAFF` | 分页查询用户列表（支持按 `roleCode`、`keyword`、`status` 筛选及 `sortBy`/`sortOrder` 多维排序） |
| A07 | `GET` | `/api/users/doctors` | 全角色 | 获取所有状态正常的医生列表（供挂号选医生与排班下拉框使用） |
| A08 | `GET` | `/api/users/roles` | `ADMIN` | 获取系统角色字典列表（供角色分配下拉选择） |
| A09 | `PUT` | `/api/users/{userId}/status` | `ADMIN` | 启用/禁用用户账号（`status`: 0/1） |
| A10 | `PUT` | `/api/users/batch-status` | `ADMIN` | 批量启用/禁用用户账号（`userIds`, `status`，禁止包含当前管理员自身） |
| A11 | `PUT` | `/api/users/{userId}/role` | `ADMIN` | 分配/修改用户角色与医生擅长科室（`roleId`, `specialty`，禁止自我降级） |
| A12 | `POST` | `/api/pets` | `OWNER`, `STAFF`, `ADMIN` | 新增宠物档案（宠主自动绑定本人 `ownerId`，前台可代建） |
| A13 | `GET` | `/api/pets` | 全角色 | 查询宠物列表（宠主仅见本人名下，支持 `species`、`keyword` 筛选与 `sortBy`/`sortOrder` 多维排序） |
| A14 | `PUT` / `DELETE` | `/api/pets/{petId}` | `OWNER`, `STAFF`, `ADMIN` | 编辑宠物资料 / 逻辑删除宠物档案（宠主需校验归属） |
| A15 | `DELETE` | `/api/pets/batch` | `ADMIN` | 管理员批量逻辑删除宠物档案（`petIds`） |
| A16 | `POST` / `GET` | `/api/vaccines` & `/api/vaccines/alerts` | 写：`DOCTOR`, `STAFF`, `ADMIN`；读：全角色 | 录入免疫/驱虫记录；查询某宠物免疫史；`/alerts` 返回未来 30 天内到期及已过期的免疫预警列表 |
| A17 | `GET` | `/api/audit-logs` & `/api/admin/dashboard` | `ADMIN` | 分页检索系统操作审计日志（支持 `module`/`status`/`keyword`）；获取后台系统数据总览看板指标 |

### 6.2 模块 B：在线挂号与门诊诊疗（成员 B，10 个接口）

| 编号 | 方法 | URL 路径 | 允许角色 | 功能说明与核心入参 |
| --- | --- | --- | --- | --- |
| B01 | `POST` | `/api/schedules` | `STAFF`, `ADMIN` | 新增医生排班（`doctorId`, `workDate`, `timeSlot`, `consultFee`, `totalQuota`） |
| B02 | `GET` | `/api/schedules` | 全角色 | 查询排班列表（支持按日期范围、医生 ID、仅看有余号筛选） |
| B03 | `PUT` | `/api/schedules/{scheduleId}/status` | `STAFF`, `ADMIN` | 停诊/恢复排班 |
| B04 | `POST` | `/api/appointments` | `OWNER`, `STAFF` | 提交挂号预约（事务原子扣减 `remaining_quota`） |
| B05 | `GET` | `/api/appointments` | 全角色 | 分页查询预约单（宠主看本人；医生看本人坐诊队列；前台看全院） |
| B06 | `PUT` | `/api/appointments/{apptId}/cancel` | `OWNER`, `STAFF`, `ADMIN` | 取消预约并返还号源（仅 `status=0` 可操作） |
| B07 | `PUT` | `/api/appointments/{apptId}/call` | `DOCTOR` | 医生叫号开始接诊（预约状态 `0 → 1`） |
| B08 | `POST` | `/api/medical-records` | `DOCTOR` | 提交电子病历与处方数组（跨模块事务：写病历 + 扣库存 + 写处方 + 生成门诊账单） |
| B09 | `GET` | `/api/medical-records/{emrId}` | 全角色 | 查询电子病历详情（MyBatis `resultMap` `<collection>` 级联返回全部处方明细，宠主校验归属） |
| B10 | `GET` | `/api/medical-records/pet/{petId}` | 全角色 | 按宠物 ID 查询该宠物历史全部电子病历时间线 |

### 6.3 模块 C：宠物寄养与照护服务（成员 C，11 个接口）

| 编号 | 方法 | URL 路径 | 允许角色 | 功能说明与核心入参 |
| --- | --- | --- | --- | --- |
| C01 | `POST` / `PUT` | `/api/cages` & `/api/cages/{cageId}` | `STAFF`, `ADMIN` | 新增/编辑寄养笼位与单价 |
| C02 | `GET` | `/api/cages/available` | 全角色 | 核心检索接口：输入 `checkInDate`、`checkOutDate`、`roomType`，过滤掉区间冲突笼位，返回可订笼位列表 |
| C03 | `PUT` | `/api/cages/{cageId}/status` | `STAFF`, `ADMIN` | 更新笼位状态（如消毒完成 `3 → 1`、设为维修 `0`） |
| C04 | `POST` | `/api/boarding-orders` | `OWNER`, `STAFF` | 创建寄养预约订单（`FOR UPDATE` 行锁防并发撞笼） |
| C05 | `GET` | `/api/boarding-orders` | 全角色 | 分页查询寄养订单（按状态、宠主、日期筛选） |
| C06 | `PUT` | `/api/boarding-orders/{orderId}/cancel` | `OWNER`, `STAFF`, `ADMIN` | 取消待入住订单（`0 → 4`） |
| C07 | `PUT` | `/api/boarding-orders/{orderId}/check-in` | `STAFF`, `ADMIN` | 办理入住（订单 `0 → 1`，笼位 `1 → 2`） |
| C08 | `PUT` | `/api/boarding-orders/{orderId}/check-out` | `STAFF`, `ADMIN` | 办理退房结算（计算实际天数、订单 `1 → 2`、笼位 `2 → 3`、跨模块生成寄养账单） |
| C09 | `POST` | `/api/boarding-orders/{orderId}/care-logs` | `STAFF`, `ADMIN` | 护工提交每日照护打卡（支持附带图片 URL） |
| C10 | `GET` | `/api/boarding-orders/{orderId}/care-logs` | 全角色 | 查看指定寄养订单的每日照护日志列表（按日期倒序） |
| C11 | `POST` / `PUT` / `GET` | `/api/reviews` & `/api/reviews/{reviewId}/reply` | 写：`OWNER`；回：`STAFF`, `ADMIN`；读：全角色 | 宠主对已完成寄养单评分评价；前台回复评价；查询评价列表与平均好评率 |

### 6.4 模块 D：药品库存与财务结算（成员 D，10 个接口）

| 编号 | 方法 | URL 路径 | 允许角色 | 功能说明与核心入参 |
| --- | --- | --- | --- | --- |
| D01 | `POST` / `PUT` | `/api/inventory` & `/api/inventory/{itemId}` | `STAFF`, `ADMIN` | 新增药品/耗材主数据；修改单价、预警阈值、上下架状态 |
| D02 | `GET` | `/api/inventory` | `DOCTOR`, `STAFF`, `ADMIN` | 分页检索库存（支持按分类、品名、状态及 `lowStockOnly=true` 低库存预警筛选） |
| D03 | `POST` | `/api/inventory/{itemId}/stock-in` | `STAFF`, `ADMIN` | 采购入库或盘盈调增（原子加库存并写 `stock_log`） |
| D04 | `POST` | `/api/inventory/{itemId}/stock-adjust` | `STAFF`, `ADMIN` | 手动盘亏报损调减（校验余量非负并写 `stock_log`） |
| D05 | `GET` | `/api/stock-logs` | `STAFF`, `ADMIN` | 分页查询出入库流水（按药品 ID、变动类型、时间段筛选） |
| D06 | `GET` | `/api/bills` | 全角色 | 分页查询账单列表（宠主仅看本人，员工可按支付状态、业务来源筛选） |
| D07 | `GET` | `/api/bills/{billId}` | 全角色 | 查询账单详情（MyBatis `resultMap` `<collection>` 级联返回全部 `bill_detail` 费用项） |
| D08 | `POST` | `/api/bills/{billId}/pay` | `OWNER`, `STAFF`, `ADMIN` | 支付核销账单（传入 `payMethod`，幂等更新，寄养账单同步回调订单完成） |
| D09 | `PUT` | `/api/bills/{billId}/void` | `ADMIN` | 作废未支付账单（`0 → 2`） |
| D10 | `GET` | `/api/reports/overview` | `ADMIN` | 院务统计报表：按时间范围返回门诊/寄养分类营收总额、近 7/30 天营收趋势、热销/高频用药 Top 10、低库存告警数 |

> **公共文件上传接口**（放入 `common` 或由成员 A/C 任一提供）：`POST /api/files/upload`（`multipart/form-data`，校验扩展名仅允许 `jpg/jpeg/png/webp` 且大小不超过 5MB，以 UUID 重命名存入本地目录并返回 `/uploads/yyyyMM/uuid.png` 供宠物头像与护工打卡复用）。

---

## 七、SSM 核心配置防坑规范与联调验收清单

### 7.1 SSM 核心配置避坑指南（纯 Java Config 版，必读）

1. **严格隔离 Spring 父子容器扫描范围**：
* `SpringConfig`（父容器）：扫描 `com.petcare.*.service`（及 `com.petcare.common`），配置 `@MapperScan("com.petcare.*.mapper")` 与 `@EnableTransactionManagement(proxyTargetClass = true)`，注册 `DruidDataSource`、`MybatisSqlSessionFactoryBean` 和 `DataSourceTransactionManager`。
* `SpringMvcConfig`（子容器）：使用 `@EnableWebMvc`，仅扫描 `com.petcare.*.controller`、`com.petcare.common.exception`、`com.petcare.common.aop`，并启用 `@EnableAspectJAutoProxy(proxyTargetClass = true)`。
* *原因*：若子容器把 `@Service` 也扫描了一遍，会导致 `@Transactional` 事务代理完全失效，跨模块扣库存回滚将彻底失灵。


2. **Jackson 日期与跨域统一配置**：
* 在 `SpringMvcConfig` 中通过 `extendMessageConverters` 配置 `MappingJackson2HttpMessageConverter`，注册 `JavaTimeModule`，统一将 `LocalDate` 序列化为 `yyyy-MM-dd`，`LocalDateTime` 序列化为 `yyyy-MM-dd HH:mm:ss`，时区锁定 `GMT+8`。
* 在 `SpringMvcConfig.addCorsMappings` 中全局放行前端开发端口的跨域请求（允许 `GET, POST, PUT, DELETE, OPTIONS` 与 `Authorization` Header，`allowCredentials(true)`）。


3. **MyBatis-Plus 关键设置**：
* `SpringConfig.sqlSessionFactory` 中通过 `MybatisConfiguration` 开启 `setMapUnderscoreToCamelCase(true)`（数据库下划线自动映射 Java 驼峰）与 `Log4jImpl` SQL 日志，并注册 `PaginationInnerInterceptor(DbType.MYSQL)` 与 `mapperLocations`（`classpath*:mapper/**/*.xml`）。
* MyBatis 级联查询（如 `medical_record` 带 `prescription_item` 列表、`bill_order` 带 `bill_detail` 列表）时，注意避免在带 `<collection>` 的一对多连接查询上直接套用分页插件（会导致总条数按明细行计算错误）；列表页先分页主表，详情页再用 `resultMap` 级联查明细。


4. **文件上传大小与静态映射**：
* `WebInitializer` 通过 `customizeRegistration` 配置 `MultipartConfigElement`（单文件最大 5MB，`5242880`），并在 `SpringMvcConfig` 中注册 `StandardServletMultipartResolver` 与 `addResourceHandlers("/uploads/**")`（路径外置至 `jdbc.properties`），避免 Tomcat 重新部署清空已上传图片。



### 7.2 四人协作开发与验收里程碑

1. **阶段一：骨架与库表冻结（第 1 天）**
* 全员在本地 MySQL 执行第 3.3 节建表脚本并插入公共测试种子数据（1 名管理员、2 名医生、2 名护工、3 名宠主、4 只宠物、5 种药品、6 个笼位）。
* 队长搭建 `common` 包、SSM 配置文件与 `pom.xml`，验证 `/api/auth/login` 跑通并合并至 `main`。


2. **阶段二：四分支并行开发（第 2–7 天）**
* 四人分别切出 `feat/module-a`、`feat/module-b`、`feat/module-c`、`feat/module-d` 分支并行编码与 Postman 自测。
* 在未联调前，成员 B/C/D 直接按第五节接口签名依赖接口，必要时写轻量 Stub 类自测。


3. **阶段三：跨模块闭环联调验收用例（第 8–10 天）**
验收答辩前必须端到端跑通以下 **4 条全链路场景**，即宣告项目达标：
* **闭环 1（门诊诊疗全链路）**：宠主注册并建档宠物 → 前台给医生排班（号源 1）→ 宠主挂号成功（余号变 0，第二人挂号报错 `30002`）→ 医生叫号并提交病历 + 2 种处方药 → 验证库存精准扣减、`stock_log` 生成 2 条负向流水、`bill_order` 自动生成且明细含诊疗费 + 2 项药费 → 宠主支付账单成功。
* **闭环 2（库存不足事务回滚验证）**：医生开具数量大于当前库存的处方药 → 接口返回 `50002` → 核查数据库确认 `medical_record`、`prescription_item`、`stock_log`、`bill_order` 均零脏数据残留，`clinic_appointment` 仍保持“就诊中”。
* **闭环 3（寄养防撞笼与照护评价全链路）**：宠主查询可用笼位并预订 3 晚 → 另一宠主预订同笼位重叠日期报错 `40002` → 前台办理入住（笼位变“入住中”）→ 护工上传 2 条带图照护日志 → 宠主端可见日志 → 前台办理提前 1 天退房（按实际 2 晚生成寄养账单，笼位变“待消毒”）→ 支付账单后订单自动变为“已完成” → 宠主发表 5 星评价，前台回复。
* **闭环 4（权限拦截与审计日志验证）**：使用宠主 Token 请求 `POST /api/inventory/{id}/stock-in` 或查看他人宠物档案 → 分别被拦截返回 `10003` 与 `20004`；检查 `logs/petcare-audit.log` 确认所有写操作均被 Spring AOP 记录了操作人与接口耗时。