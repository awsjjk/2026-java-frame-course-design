# PetCare 系统设计图集（架构图 · E-R 图 · 业务流程图）

> 本文档使用标准 Mermaid 语法绘制，支持在 GitHub、VS Code、Typora 及各类 Markdown 渲染器中直接预览或导出为 PNG/SVG 插入结题报告。

---

## 一、系统总体架构图

展示前后端分离架构下，Tomcat 9 容器内 **Spring MVC 子容器（Web/AOP 层）** 与 **Spring 根容器（Service/Mapper/事务层）** 的严格隔离关系，以及四大业务模块与公共骨架的协同方式：

```mermaid
flowchart TB
    subgraph Client["前端表现层（原生 H5 + Fetch API）"]
        UI_AUTH["登录 / 注册 / 退出"]
        UI_A["模块 A 界面（宠物档案 / 免疫预警 / 人员与角色 / 审计日志）"]
        UI_BCD["模块 B / C / D 界面（排班诊疗 / 寄养照护 / 库存财务）"]
    end

    subgraph WebContainer["Apache Tomcat 9 Web 容器（WebInitializer 无 web.xml）"]
        subgraph MvcCtx["Spring MVC 子容器（SpringMvcConfig）"]
            CORS["CORS 跨域 + UTF-8 编码过滤器"]
            INTERCEPTOR["AuthInterceptor（JWT 解析 + TokenBlacklist 退出校验 + UserContext）"]
            AOP_AUDIT["AuditLogAspect（@Order 1 · @AuditLog 环绕采集与落库）"]
            AOP_ROLE["RequireRoleAspect（@Order 2 · @RequireRole AOP 权限校验）"]
            EX_HANDLER["GlobalExceptionHandler（统一 Result 响应与参数校验拦截）"]

            subgraph Controllers["RESTful Controllers"]
                C_A["模块 A：Auth / User / Pet / Vaccine / AuditLog Controller"]
                C_B["模块 B：Schedule / Appointment / MedicalRecord Controller"]
                C_C["模块 C：Cage / BoardingOrder / CareLog / Review Controller"]
                C_D["模块 D：Inventory / StockLog / Bill / Report Controller"]
                C_COMMON["公共：FileUploadController"]
            end
        end

        subgraph RootCtx["Spring 根容器（SpringConfig · DataSourceTransactionManager）"]
            subgraph Services["业务逻辑层（@Transactional 声明式事务）"]
                S_A["模块 A Services + UserFacadeService + AuditLogServiceImpl（REQUIRES_NEW）"]
                S_B["模块 B Services（调用 UserFacade / InventoryFacade / BillFacade）"]
                S_C["模块 C Services（调用 UserFacade / BillFacade + BoardingCallback）"]
                S_D["模块 D Services + InventoryFacade / BillFacade + BoardingCompletionNotifier"]
            end

            subgraph DataAccess["持久层（MyBatis-Plus 3.5.3.1）"]
                MP["BaseMapper + PaginationInnerInterceptor + Mapper XML JOIN"]
                DRUID["Alibaba Druid 1.2.20 连接池"]
            end
        end
    end

    subgraph Infra["基础设施与存储层"]
        MYSQL[("MySQL 8.0（petcare_db · 16 张核心表 + sys_audit_log）")]
        FILES["本地静态文件存储（/uploads/**）"]
        LOG4J["Log4j 审计与 SQL 日志输出"]
    end

    UI_AUTH & UI_A & UI_BCD -->|"HTTP / JSON + Authorization Bearer JWT"| CORS
    CORS --> INTERCEPTOR
    INTERCEPTOR --> AOP_AUDIT
    AOP_AUDIT --> AOP_ROLE
    AOP_ROLE --> C_A & C_B & C_C & C_D & C_COMMON
    C_A & C_B & C_C & C_D -.->|"异常处理"| EX_HANDLER

    C_A --> S_A
    C_B --> S_B
    C_C --> S_C
    C_D --> S_D
    AOP_AUDIT -->|"AuditLogPersistencePort"| S_A
    AOP_AUDIT --> LOG4J
    C_COMMON --> FILES

    S_A & S_B & S_C & S_D --> MP
    MP --> DRUID
    DRUID --> MYSQL
```

---

## 二、数据库 E-R 图

### 2.1 模块 A 与审计表精细 E-R 图（5 张核心表）

重点展示模块 A 负责的 `sys_role`、`sys_user`、`pet_profile`、`pet_vaccine_record` 以及公共审计日志表 `sys_audit_log` 的字段级实体关系：

```mermaid
erDiagram
    sys_role ||--o{ sys_user : "1:N 分配角色"
    sys_user ||--o{ pet_profile : "1:N 宠主名下宠物"
    pet_profile ||--o{ pet_vaccine_record : "1:N 免疫驱虫记录"
    sys_user ||--o{ pet_vaccine_record : "1:N 接种操作人"
    sys_user ||--o{ sys_audit_log : "0..1:N 操作审计留痕"

    sys_role {
        BIGINT role_id PK "角色主键ID"
        VARCHAR role_code UK "ADMIN/DOCTOR/STAFF/OWNER"
        VARCHAR role_name "角色中文名"
        VARCHAR description "角色说明"
        DATETIME created_at "创建时间"
    }

    sys_user {
        BIGINT user_id PK "用户主键ID"
        BIGINT role_id FK "所属角色ID"
        VARCHAR username UK "登录账号"
        VARCHAR password_hash "BCrypt加密密码"
        VARCHAR real_name "真实姓名"
        VARCHAR phone UK "手机号"
        VARCHAR specialty "医生擅长科室/职称"
        TINYINT status "0禁用 1正常"
        DATETIME created_at "创建时间"
    }

    pet_profile {
        BIGINT pet_id PK "宠物主键ID"
        BIGINT owner_id FK "所属宠主ID"
        VARCHAR pet_name "宠物昵称"
        VARCHAR species "物种:猫/狗/异宠"
        VARCHAR breed "品种"
        TINYINT gender "0未知 1公 2母"
        DATE birth_date "出生日期"
        DECIMAL weight_kg "体重kg"
        TINYINT is_neutered "是否绝育"
        TINYINT is_deleted "逻辑删除 0/1"
    }

    pet_vaccine_record {
        BIGINT record_id PK "记录主键ID"
        BIGINT pet_id FK "关联宠物ID"
        VARCHAR vaccine_name "疫苗或驱虫药名称"
        TINYINT vaccine_type "1核心 2狂犬 3内驱 4外驱"
        DATE vaccinated_date "接种日期"
        DATE next_due_date "下次到期预警日期"
        BIGINT operator_id FK "操作人ID"
    }

    sys_audit_log {
        BIGINT log_id PK "审计日志主键ID"
        VARCHAR module "业务模块"
        VARCHAR action "操作描述"
        BIGINT user_id "操作人ID(可空)"
        VARCHAR username "操作人用户名快照"
        VARCHAR role_code "操作人角色编码"
        VARCHAR request_method "HTTP方法"
        VARCHAR request_uri "请求路径"
        VARCHAR status "SUCCESS/FAIL"
        VARCHAR error_message "失败异常摘要"
        BIGINT cost_ms "接口耗时ms"
        DATETIME created_at "发生时间"
    }
```

### 2.2 全系统 16 张核心业务表 + 1 张审计日志表全局 E-R 图

展示四个业务模块（每模块 4 张强关联表）及 `sys_audit_log` 之间的完整主外键拓扑关系：

```mermaid
erDiagram
    %% 模块 A：用户权限与宠物档案
    sys_role ||--o{ sys_user : "fk_user_role"
    sys_user ||--o{ pet_profile : "fk_pet_owner"
    pet_profile ||--o{ pet_vaccine_record : "fk_vaccine_pet"
    sys_user ||--o{ pet_vaccine_record : "fk_vaccine_operator"
    sys_user ||--o{ sys_audit_log : "audit_operator"

    %% 模块 B：在线挂号与门诊诊疗
    sys_user ||--o{ doctor_schedule : "fk_schedule_doctor"
    doctor_schedule ||--o{ clinic_appointment : "fk_appt_schedule"
    pet_profile ||--o{ clinic_appointment : "fk_appt_pet"
    sys_user ||--o{ clinic_appointment : "fk_appt_owner"
    clinic_appointment ||--o| medical_record : "fk_emr_appt (1:1)"
    pet_profile ||--o{ medical_record : "fk_emr_pet"
    sys_user ||--o{ medical_record : "fk_emr_doctor"
    medical_record ||--o{ prescription_item : "fk_presc_emr"
    inventory_item ||--o{ prescription_item : "fk_presc_item"

    %% 模块 C：宠物寄养与照护服务
    boarding_cage ||--o{ boarding_order : "fk_boarding_cage"
    pet_profile ||--o{ boarding_order : "fk_boarding_pet"
    sys_user ||--o{ boarding_order : "fk_boarding_owner"
    boarding_order ||--o{ boarding_care_log : "fk_care_order"
    sys_user ||--o{ boarding_care_log : "fk_care_staff"
    boarding_order ||--o| service_review : "fk_review_order (1:1)"
    sys_user ||--o{ service_review : "fk_review_owner"

    %% 模块 D：药品库存与财务结算
    inventory_item ||--o{ stock_log : "fk_stock_item"
    sys_user ||--o{ stock_log : "fk_stock_operator"
    sys_user ||--o{ bill_order : "fk_bill_owner"
    sys_user ||--o{ bill_order : "fk_bill_operator"
    bill_order ||--o{ bill_detail : "fk_detail_bill"
    inventory_item ||--o{ bill_detail : "fk_detail_item"

    sys_role {
        BIGINT role_id PK
        VARCHAR role_code UK
    }
    sys_user {
        BIGINT user_id PK
        BIGINT role_id FK
        VARCHAR username UK
        VARCHAR phone UK
    }
    pet_profile {
        BIGINT pet_id PK
        BIGINT owner_id FK
        TINYINT is_deleted
    }
    pet_vaccine_record {
        BIGINT record_id PK
        BIGINT pet_id FK
        DATE next_due_date
    }
    sys_audit_log {
        BIGINT log_id PK
        VARCHAR module
        VARCHAR status
    }
    doctor_schedule {
        BIGINT schedule_id PK
        BIGINT doctor_id FK
        DATE work_date
        INT remaining_quota
        INT version
    }
    clinic_appointment {
        BIGINT appt_id PK
        VARCHAR appt_no UK
        BIGINT schedule_id FK
        BIGINT pet_id FK
        TINYINT status
    }
    medical_record {
        BIGINT emr_id PK
        BIGINT appt_id UK
        BIGINT pet_id FK
        BIGINT doctor_id FK
    }
    prescription_item {
        BIGINT presc_id PK
        BIGINT emr_id FK
        BIGINT item_id FK
        INT quantity
    }
    boarding_cage {
        BIGINT cage_id PK
        VARCHAR cage_code UK
        TINYINT status
        TINYINT is_deleted
    }
    boarding_order {
        BIGINT order_id PK
        VARCHAR order_no UK
        BIGINT cage_id FK
        BIGINT pet_id FK
        TINYINT status
    }
    boarding_care_log {
        BIGINT log_id PK
        BIGINT order_id FK
        BIGINT caretaker_id FK
        DATE log_date
    }
    service_review {
        BIGINT review_id PK
        BIGINT order_id UK
        BIGINT owner_id FK
        TINYINT rating
    }
    inventory_item {
        BIGINT item_id PK
        VARCHAR sku_code UK
        INT stock_qty
        INT version
        TINYINT is_deleted
    }
    stock_log {
        BIGINT log_id PK
        BIGINT item_id FK
        TINYINT change_type
        INT change_qty
    }
    bill_order {
        BIGINT bill_id PK
        VARCHAR bill_no UK
        BIGINT owner_id FK
        TINYINT biz_type
        BIGINT biz_id
        TINYINT pay_status
    }
    bill_detail {
        BIGINT detail_id PK
        BIGINT bill_id FK
        BIGINT item_id FK
        DECIMAL subtotal_amount
    }
```

---

## 三、核心业务流程图

### 3.1 模块 A：JWT 认证 + Spring AOP 权限校验 + 审计日志落库时序图

展示一次受保护写请求（如管理员分配用户角色 `PUT /api/users/{id}/role`）在拦截器、双 AOP 切面与独立事务之间的完整链路：

```mermaid
sequenceDiagram
    actor Client as 前端浏览器
    participant AuthInt as AuthInterceptor
    participant Blacklist as TokenBlacklist
    participant AuditAOP as AuditLogAspect (@Order 1)
    participant RoleAOP as RequireRoleAspect (@Order 2)
    participant Ctrl as UserController
    participant AuditSvc as AuditLogServiceImpl (REQUIRES_NEW)
    participant DB as MySQL (petcare_db)

    Client->>AuthInt: PUT /api/users/5/role (Authorization: Bearer JWT)
    AuthInt->>Blacklist: isBlacklisted(token)?
    alt Token 已退出登录或无效
        AuthInt-->>Client: Result(10002, "未登录或登录已退出")
    else Token 有效
        AuthInt->>AuthInt: 解析 Claims 并写入 UserContext(ThreadLocal)
        AuthInt->>AuditAOP: 放行进入目标 Controller 代理
        AuditAOP->>RoleAOP: proceed() 进入权限校验切面
        RoleAOP->>RoleAOP: 读取方法/类 @RequireRole 对比 UserContext.roleCode
        alt 角色不匹配（越权访问）
            RoleAOP--xAuditAOP: 抛出 BizException(10003)
            AuditAOP->>AuditSvc: record(status=FAIL, error="无权限访问该接口")
            AuditSvc->>DB: INSERT INTO sys_audit_log (独立事务提交)
            AuditAOP-->>Client: GlobalExceptionHandler 返回 Result(10003)
        else 角色校验通过
            RoleAOP->>Ctrl: 执行 updateRole() 与 UserServiceImpl 事务
            Ctrl->>DB: UPDATE sys_user SET role_id = ?
            Ctrl-->>AuditAOP: 返回 Result(200, UserSimpleVO)
            AuditAOP->>AuditSvc: record(status=SUCCESS, costMs)
            AuditSvc->>DB: INSERT INTO sys_audit_log (独立事务提交)
            AuditAOP-->>Client: 返回 Result(200, UserSimpleVO)
        end
        AuthInt->>AuthInt: afterCompletion() 调用 UserContext.clear()
    end
```

### 3.2 模块 A：用户注册、登录、退出与角色分配业务流程图

```mermaid
flowchart TD
    Start(["用户发起认证/账号操作"]) --> Branch{"操作类型"}

    Branch -->|"宠主注册"| RegCheck["校验 username 与 phone 唯一性"]
    RegCheck -->|"已存在"| RegErr["抛出 BizException(20003)"]
    RegCheck -->|"唯一"| RegSave["BCrypt 加密密码 · 绑定 OWNER 角色 · 入库"]
    RegSave --> RegOk(["返回脱敏 UserSimpleVO"])

    Branch -->|"账号登录"| LoginCheck["查询用户并校验 BCrypt 密码"]
    LoginCheck -->|"错误"| LoginErr["抛出 BizException(20001)"]
    LoginCheck -->|"正确"| StatusCheck{"账号状态 status == 1?"}
    StatusCheck -->|"已禁用"| DisabledErr["抛出 BizException(20002)"]
    StatusCheck -->|"正常"| IssueJwt["签发 24h HS256 JWT（含 userId/username/roleCode）"]
    IssueJwt --> LoginOk(["返回 LoginVO（token + user）"])

    Branch -->|"退出登录"| ExtractToken["提取 Bearer Token 并解析过期时间"]
    ExtractToken --> AddBlacklist["写入 TokenBlacklist（惰性清理过期项）"]
    AddBlacklist --> LogoutOk(["退出成功，旧 Token 立即失效"])

    Branch -->|"管理员分配角色"| AopRole["AOP 校验 ADMIN 角色"]
    AopRole --> TargetCheck["校验目标用户与目标角色存在性"]
    TargetCheck --> SelfCheck{"是否修改登录管理员自身为非 ADMIN?"}
    SelfCheck -->|"是"| SelfErr["抛出 BizException(10001 禁止自我降级)"]
    SelfCheck -->|"否"| UpdateRole["更新 sys_user.role_id 及医生 specialty"]
    UpdateRole --> RoleOk(["返回更新后 UserSimpleVO"])
```

### 3.3 模块 A：宠物档案防越权与免疫 30 天到期预警流程图

```mermaid
flowchart TD
    PetReq(["用户请求宠物档案或免疫预警"]) --> Action{"操作类型"}

    Action -->|"编辑/删除宠物"| LoadPet["按 petId 查询 pet_profile（is_deleted=0）"]
    LoadPet -->|"不存在"| NotFound["抛出 BizException(10004)"]
    LoadPet -->|"存在"| OwnerGuard{"当前角色为 OWNER 且 owner_id != userId?"}
    OwnerGuard -->|"是（越权）"| Deny["抛出 BizException(20004 禁止越权操作)"]
    OwnerGuard -->|"否（合法）"| ExecPet["执行更新或逻辑删除（is_deleted = 1）"]

    Action -->|"录入免疫记录"| VacRole["AOP 校验 DOCTOR / STAFF / ADMIN"]
    VacRole --> DateCheck{"nextDueDate >= vaccinatedDate?"}
    DateCheck -->|"否"| DateErr["抛出 BizException(10001)"]
    DateCheck -->|"是"| SaveVac["写入 pet_vaccine_record 并关联操作人"]

    Action -->|"查询免疫预警"| ScopeFilter{"角色为 OWNER?"}
    ScopeFilter -->|"是"| FilterOwner["附加 owner_id = currentUserId 数据隔离"]
    ScopeFilter -->|"否"| FilterAll["全院宠物范围"]
    FilterOwner & FilterAll --> QueryAlert["查询 next_due_date <= today + 30 天（JOIN pet_profile/sys_user）"]
    QueryAlert --> Enrich["计算 daysRemaining 与 expired 布尔标记"]
    Enrich --> AlertDone(["返回分页预警列表 PageResult"])
```

### 3.4 全系统跨模块核心闭环流程图（诊疗闭环 & 寄养闭环）

```mermaid
flowchart LR
    subgraph ModuleA["模块 A 底座（主数据与安全）"]
        A1["UserFacadeService\n宠主归属/医生校验"]
    end

    subgraph ClinicFlow["门诊诊疗闭环（模块 B → 模块 D）"]
        B1["宠主在线挂号\n乐观锁扣减号源"] --> B2["医生叫号接诊\n状态 0 → 1"]
        B2 --> B3["提交电子病历与处方\n状态 1 → 2"]
        B3 -->|"InventoryFacadeService"| D1["校验上架与乐观锁扣库存\n写 stock_log 出库流水"]
        D1 -->|"BillFacadeService"| D2["幂等生成门诊账单\nbiz_type=1 + bill_detail"]
    end

    subgraph BoardingFlow["寄养照护闭环（模块 C → 模块 D → 回调模块 C）"]
        C1["日期区间防冲突预约\n订单状态 0"] --> C2["前台办理入住\n订单 0→1 · 笼位 1→2"]
        C2 --> C3["护工每日照护打卡\nboarding_care_log"]
        C3 --> C4["办理退房结算\n订单 1→2 · 笼位 2→3"]
        C4 -->|"BillFacadeService"| D3["幂等生成寄养账单\nbiz_type=2 + bill_detail"]
        D3 --> D4["收银支付核销\npay_status 0 → 1"]
        D4 -->|"afterCommit + REQUIRES_NEW 回调"| C5["寄养订单状态 2 → 3\n开放宠主评价"]
    end

    A1 -.-> B1
    A1 -.-> C1
```
