# 协作与开发约束（AGENTS.md）

## 1. Git 分支与合并红线（强制遵守）

- **无论有无仓库写入或管理员权限，严禁直接向主分支（`main`）推送（push）或合并（merge）代码！**
- **所有代码变更必须在各自的功能分支上开发提交，并一律通过 Pull Request（PR）发起合并请求，经代码评审与检查通过后方可合入 `main`。**
- 禁止对 `main` 执行 `git push origin main`、`git push --force` 或本地 `git merge` 后直接推送主分支。

## 2. 分支与模块包名对应关系

本项目采用「公共底座 + 4 个业务模块独立分包」架构，请严格在自己负责的分支与包名下开发，避免跨模块修改引发冲突：

| 分支名称 | 负责范围 | Java 独立包名 | MyBatis XML 目录 |
| :--- | :--- | :--- | :--- |
| `feat/module-a` | 模块一：账号认证、RBAC 权限、AOP 权限与审计日志 | `com.cms.system` | `src/main/resources/mapper/system/` |
| `feat/module-b` | 模块二：多级分类、文章采编、批量操作、历史版本与审核流 | `com.cms.content` | `src/main/resources/mapper/content/` |
| `feat/module-c` | 模块三：统一媒资库、站点与轮播公告配置、企业门户前台 | `com.cms.portal` | `src/main/resources/mapper/portal/` |
| `feat/module-d` | 模块四：评论风控、DFA 敏感词、定时任务、回收站与数据看板 | `com.cms.interact` | `src/main/resources/mapper/interact/` |
| `feat/frontend` | 前端原生 JSP 页面、原生 CSS3 与原生 ES6 JS 优化 | `src/main/webapp/` | — |
| 公共底座（共享） | 注解、AOP 切面、配置、常量、异常处理、拦截器、工具类 | `com.cms.common` | — |

## 3. 技术与工程规范

1. 后端遵循 SSM（Spring 5.3 + Spring MVC + MyBatis-Plus 3.5.7）分层架构，运行容器为 **Tomcat 9**（JDK 17）。
2. 前端坚持**纯原生技术栈**（HTML5 + CSS3 + ES6 `fetch` + 原生 JSP/JSTL/EL），严禁引入 Bootstrap、Layui、jQuery、Vue 等第三方前端框架，JSP 中严禁使用 `<% ... %>` 脚本片段。
3. 涉及多表写入的业务方法须添加 `@Transactional(rollbackFor = Exception.class)`，后台写接口须配置 `@RequiresPerm` 与 `@Log`。
4. 提交 PR 前请先在本地执行 `mvn clean package` 确保编译与单元测试全部通过。
