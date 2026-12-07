# 模块一（成员 A）设计与实现说明

> 分支：`feat/module-a`　包名：`com.cms.system`（协同公共底座 `com.cms.common`）　XML：`src/main/resources/mapper/system/`
> 对应《需求规格说明书》第 3.1 节「账号认证、RBAC 权限与操作审计」。

## 1. 交付内容

### 1.1 后端代码（`com.cms.system`，43 个 Java 文件）

| 分层 | 文件 | 说明 |
| :--- | :--- | :--- |
| Entity | `SysUser` / `SysRole` / `SysMenu` | 用户（含 `isDeleted` 逻辑删除）、角色、菜单权限（含非持久化 `children` 子节点集合） |
| | `SysUserRole` / `SysRoleMenu` / `SysOperLog` | 用户-角色关联、角色-菜单关联、操作审计日志实体 |
| Mapper | `SysUserMapper` | 用户分页/CRUD、`countByUsernameIncludeDeleted` 唯一性校验（含逻辑删除用户） |
| | `SysRoleMapper` | 按用户 ID 查角色、`selectRolesByUserIds` 批量回填、`selectUserCountsByRoleIds` 批量统计 |
| | `SysMenuMapper` | 按用户 ID 查询权限菜单、`selectMenuIdsByRoleId` 查询角色已授权菜单 ID |
| | `SysUserRoleMapper` / `SysRoleMenuMapper` | 关联表 `batchInsert` 批量写入 |
| | `SysOperLogMapper` | 审计日志分页与详情查询 |
| VO | `UserVO` / `UserRoleVO` | 用户列表/详情视图（脱敏不含 `password`）、用户角色标签 |
| | `RoleVO` / `RoleUserCountVO` | 角色列表/详情视图（含 `userCount`、`menuIds`） |
| DTO | `LoginDTO` / `RegisterDTO` / `ChangePasswordDTO` | 登录、注册、修改个人密码，JSR-303 参数校验 |
| | `UserCreateDTO` / `UserUpdateDTO` / `UserStatusDTO` / `ResetPasswordDTO` / `UserRoleAssignDTO` | 用户管理全套入参校验 |
| | `RoleSaveDTO` / `RoleMenuAssignDTO` / `MenuSaveDTO` | 角色与菜单树保存、角色菜单授权入参 |
| Service | `AuthService` + `AuthServiceImpl` | 注册（默认分配 `editor`）、BCrypt 登录校验、Session 权限/导航树加载、退出与改密 |
| | `SysUserService` + `SysUserServiceImpl` | 用户分页（批量回填角色）、增删改、启停、重置密码、分配角色 |
| | `SysRoleService` + `SysRoleServiceImpl` | 角色分页（批量统计用户数）、增删改、菜单授权、绑定保护 |
| | `SysMenuService` + `SysMenuServiceImpl` | 菜单树 `O(N)` 内存组装、成环检测、子节点删除保护 |
| | `SysOperLogService` + `SysOperLogServiceImpl` | 审计日志多条件分页与详情查询 |
| Controller | `AuthApiController` | `/api/auth/**` 认证与账号安全接口 |
| | `SysUserApiController` | `/api/admin/users/**` 用户管理接口 |
| | `SysRoleApiController` | `/api/admin/roles/**` 角色管理接口 |
| | `SysMenuApiController` | `/api/admin/menus/**` 菜单权限接口 |
| | `SysOperLogApiController` | `/api/admin/operlogs/**` 操作审计日志接口 |
| | `AdminViewController` | `/admin/login`、`/admin/register`、`/admin/dashboard`、`/admin/sys/**` 页面路由 |
| 公共底座安全 | `LoginInterceptor` | 拦截 `/admin/**` 与 `/api/admin/**` 登录态校验 |
| | `PermissionAspect` / `OperLogAspect` | `@RequiresPerm` AOP 细粒度鉴权、`@Log` AOP 脱敏审计落库 |

### 1.2 MyBatis XML（5 个）

`mapper/system/SysUserMapper.xml`、`SysRoleMapper.xml`、`SysMenuMapper.xml`、`SysUserRoleMapper.xml`、`SysRoleMenuMapper.xml`。

### 1.3 原生 JSP（6 个，`/WEB-INF/views/admin/`）

| 页面 | 路由 | 说明 |
| :--- | :--- | :--- |
| `login.jsp` | `/admin/login` | 后台登录页（已登录自动跳转 `/admin/dashboard`） |
| `register.jsp` | `/admin/register` | 新用户自助注册页（默认授予内容编辑角色） |
| `sys/user-list.jsp` | `/admin/sys/users` | 用户多条件检索、新建/编辑、启停切换、重置密码、分配角色 |
| `sys/role-list.jsp` | `/admin/sys/roles` | 角色列表、绑定用户数展示、树形勾选菜单/按钮权限 |
| `sys/menu-list.jsp` | `/admin/sys/menus` | 菜单权限树（目录 `M` / 菜单 `C` / 按钮 `F`）管理与排序 |
| `sys/operlog-list.jsp` | `/admin/sys/operlogs` | 操作审计日志检索（操作人/模块/状态/时间范围）与参数详情查看 |

页面全部基于原生 HTML5 + CSS3 + ES6 `fetch`（复用 `request.js` 与 `admin.js`），未引入第三方前端框架，JSP 中无 `<% ... %>` 脚本片段。

## 2. 数据库与权限

### 2.1 涉及表

| 表 | 用途 | 关键字段 |
| :--- | :--- | :--- |
| `sys_user` | 系统用户表 | `username`（唯一索引）、`password`（BCrypt）、`status`（1 启用 / 0 禁用）、`is_deleted`（逻辑删除） |
| `sys_role` | 系统角色表 | `role_name`、`role_key`（唯一标识：`admin` / `chief_editor` / `editor`） |
| `sys_menu` | 菜单权限表 | `parent_id`（0 为顶级）、`menu_type`（`M` 目录 / `C` 菜单 / `F` 按钮）、`perms`、`is_visible` |
| `sys_user_role` | 用户角色关联表 | 联合主键 `(user_id, role_id)`，外键级联删除 |
| `sys_role_menu` | 角色菜单关联表 | 联合主键 `(role_id, menu_id)`，外键级联删除 |
| `sys_oper_log` | 操作审计日志表 | `module`、`action`、`oper_user`、`req_url`、`req_param`（脱敏）、`status`、`cost_time` |

### 2.2 权限标识

| 标识 | 说明 |
| :--- | :--- |
| `sys:user:list` / `sys:user:manage` | 查看用户列表及详情 / 新增、编辑、启停、重置密码、分配角色、删除用户 |
| `sys:role:list` / `sys:role:manage` | 查看角色列表及详情 / 新增、编辑、分配菜单权限、删除角色 |
| `sys:menu:list` / `sys:menu:manage` | 查看菜单权限树 / 新增、编辑、删除菜单与按钮权限 |
| `sys:log:list` | 查看操作审计日志分页与详情 |

后台接口通过 `@RequiresPerm`（支持 `Logical.AND` / `Logical.OR`）声明权限，写操作及认证接口挂载 `@Log(module = "...", action = "...")` 自动记录审计日志。

## 3. 接口清单（ApiFox 可直接联调）

除 `/api/auth/login` 与 `/api/auth/register` 外均需登录 Session；统一响应体 `{ code, msg, data }`，分页 `data = { total, pageNum, pageSize, pages, records }`。

### 3.1 认证与账号安全（`/api/auth`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| POST | `/register` | 公开 | `{ username, password, confirmPassword, nickname, deptName, email, phone }` |
| POST | `/login` | 公开 | `{ username, password }`，登录成功写入 Session 并返回 `LoginUser` |
| POST | `/logout` | 已登录 | 销毁当前 Session |
| GET | `/me` | 已登录 | 获取当前登录用户信息与权限集合 |
| PUT | `/password` | 已登录 | `{ oldPassword, newPassword, confirmPassword }`，成功后销毁 Session 强制重登 |

### 3.2 用户管理（`/api/admin/users`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/` | `sys:user:list` | 分页检索：`pageNum, pageSize, username, deptName, status` |
| GET | `/{id}` | `sys:user:list` | 用户详情（含已绑定 `roleIds` 与 `roles`） |
| POST | `/` | `sys:user:manage` | 新增用户（BCrypt 加密并可选绑定角色） |
| PUT | `/{id}` | `sys:user:manage` | 编辑用户基本信息与角色 |
| PUT | `/{id}/status` | `sys:user:manage` | `{ status: 0/1 }` 启用或禁用 |
| PUT | `/{id}/reset-password` | `sys:user:manage` | `{ newPassword }` 管理员重置密码 |
| PUT | `/{id}/roles` | `sys:user:manage` | `{ roleIds: [] }` 覆盖分配角色 |
| DELETE | `/{id}` | `sys:user:manage` | 逻辑删除用户 |

### 3.3 角色管理（`/api/admin/roles`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/` | `sys:role:list` | 分页检索：`pageNum, pageSize, roleName, roleKey` |
| GET | `/all` | `sys:role:list` 或 `sys:user:list` | 全量角色下拉列表 |
| GET | `/{id}` | `sys:role:list` | 角色详情（含已授权 `menuIds`） |
| POST | `/` | `sys:role:manage` | `{ roleName, roleKey, remark, menuIds }` 新增角色 |
| PUT | `/{id}` | `sys:role:manage` | 编辑角色信息及菜单授权 |
| PUT | `/{id}/menus` | `sys:role:manage` | `{ menuIds: [] }` 单独分配菜单权限 |
| DELETE | `/{id}` | `sys:role:manage` | 删除角色（已绑定用户时拒绝） |

### 3.4 菜单权限管理（`/api/admin/menus`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/tree` | `sys:menu:list` 或 `sys:role:list` | 完整菜单权限树（目录 + 菜单 + 按钮） |
| GET | `/` | `sys:menu:list` | 扁平排序全量菜单列表 |
| GET | `/{id}` | `sys:menu:list` | 单个菜单权限详情 |
| POST | `/` | `sys:menu:manage` | `{ parentId, menuName, menuType, path, perms, sortOrder, isVisible }` |
| PUT | `/{id}` | `sys:menu:manage` | 编辑菜单权限（含成环校验） |
| DELETE | `/{id}` | `sys:menu:manage` | 删除菜单权限（存在子节点时拒绝） |

### 3.5 操作审计日志（`/api/admin/operlogs`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/` | `sys:log:list` | 分页检索：`pageNum, pageSize, operUser, module, status, startTime, endTime` |
| GET | `/{id}` | `sys:log:list` | 日志详情（含脱敏请求参数与异常摘要） |

时间过滤参数兼容 `yyyy-MM-dd`（起止自动补全当天 `00:00:00` 与 `23:59:59`）、`yyyy-MM-dd'T'HH:mm[:ss]` 及 `yyyy-MM-dd HH:mm:ss`。

## 4. 关键实现说明

### 4.1 认证流程与动态导航树组装

1. **密码加密与注册兜底**：统一通过 `PasswordUtil` 使用 BCrypt 强度 10 哈希存储密码；自助注册时校验两次密码一致性及用户名全局唯一性（`countByUsernameIncludeDeleted` 包含已逻辑删除账号，避免唯一索引冲突），并默认绑定 `editor`（内容编辑）角色。
2. **登录加载权限快照**：`AuthServiceImpl.login` 验证账号密码与启用状态后，查询角色 `roleKeys`；若包含 `admin` 则直接加载全量菜单，否则按用户关联角色去重查询授权菜单。随后向 `HttpSession` 写入三项状态：
   - `SESSION_LOGIN_USER`：`LoginUser`（含用户基本信息、`roleKeys`、`perms`）
   - `SESSION_PERMS`：权限标识集合 `Set<String>`
   - `SESSION_MENUS`：经 `buildVisibleNavTree` 过滤后的侧边栏菜单树（仅保留可见的目录 `M` 与菜单 `C`，剔除按钮 `F` 及没有任何可见子菜单的空目录）。
3. **改密强制重登**：`changePassword` 校验原密码通过并更新密文后，立即调用 `session.invalidate()` 销毁会话，防止旧会话继续持有凭证。

### 4.2 登录拦截器与 AOP 双层防线

- **第一层（`LoginInterceptor`）**：拦截 `/admin/**` 与 `/api/admin/**`，放行公开页与登录/注册接口。未登录访问 API / Ajax 请求返回 HTTP 401 JSON；未登录访问 JSP 页面重定向至 `/admin/login`。
- **第二层（`PermissionAspect`，`@Order(1)`）**：`@Before("@annotation(requiresPerm)")` 切面拦截标注 `@RequiresPerm` 的方法。`admin` 角色直接放行；其余用户根据 `logical = Logical.AND / OR` 比对 `LoginUser.getPerms()`，不满足时记录告警日志并抛出 `ForbiddenException`（全局异常处理返回 403）。

### 4.3 AOP 操作审计日志与敏感字段脱敏

`OperLogAspect`（`@Order(2)`）以 `@Around("@annotation(operLogAnno)")` 环绕目标方法：

1. 自动过滤 `HttpServletRequest`、`HttpServletResponse`、`HttpSession`、`BindingResult` 等不可序列化对象，`MultipartFile` 仅记录文件名与字节数。
2. 通过正则 `SENSITIVE_FIELD_PATTERN` 对序列化 JSON 中的 `password`、`oldPassword`、`newPassword`、`confirmPassword`、`pwd` 字段值替换为 `******`，并截断超长参数（上限 2000 字符）。
3. 在 `finally` 块中计算耗时 `costTime` 并落库 `sys_oper_log`；登录接口在 `proceed()` 成功后再刷新一次 `operUser`，确保能记录真实登录账号；入库异常会被捕获记录而不影响主业务返回。

### 4.4 消除 N+1 查询瓶颈

| 场景 | 实现方式 |
| :--- | :--- |
| 用户分页回填角色 | `SysUserServiceImpl.pageUsers` 先分页查 `sys_user`，再提取当前页 `userIds` 执行单条 `selectRolesByUserIds`（`IN` 联表查询），内存按 `userId` 分组回填 |
| 角色分页统计用户数 | `SysRoleServiceImpl.pageRoles` 先分页查 `sys_role`，再执行单条 `selectUserCountsByRoleIds`（`GROUP BY role_id`）批量回填 `userCount` |
| 菜单权限树组装 | `SysMenuServiceImpl.listMenuTree` 单次查询全量排序菜单，利用 `LinkedHashMap<Long, SysMenu>` 以 `O(N)` 时间复杂度一次遍历挂接父子节点 |

### 4.5 安全边界与数据保护

- **防误操作保护**：禁止禁用或删除当前正在登录的账号以及内置 `admin` 账号；禁止修改 `admin` 角色的 `roleKey` 或删除 `admin` 角色。
- **角色删除保护**：删除角色前查询 `sys_user_role` 绑定数量，若仍绑定用户则拒绝删除并提示解除绑定。
- **菜单成环与删除保护**：编辑菜单时若指定非零 `parentId`，在内存中沿 `parentMap` 向上遍历祖先链并配合 `Set` 判重，阻止将父级设置为自身或子孙节点；删除菜单前校验是否存在子菜单或按钮，存在则拒绝删除。
