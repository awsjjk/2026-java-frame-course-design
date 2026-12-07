# 模块 D：互动风控、定时任务、回收站与看板

## 实现范围

本次基于 `77eaaf0` 的 CMS 项目开发，位于本地 `feat/module-d` 分支。只新增 D 模块的 Java、Mapper、页面、静态资源、测试与本说明；未修改 A/B/C、公共配置、原有页面、pom.xml 或数据库初始化脚本。变更通过功能分支提交，并通过 PR 合入主分支，不直接推送 main。

| 功能 | 行为 |
| --- | --- |
| 评论 | 文章可公开访问时允许匿名发表、回复；主评论分页，一次批量查询回复；后台检索、显隐与删除 |
| DFA 风控 | 启动加载词库，昵称和正文都校验；先匹配拦截词，再执行替换；避免重叠词绕过拦截 |
| 敏感词 | 分页查询、增删改、每次最多 500 条批量导入；失败整批回滚，事务提交后独立事务刷新双 DFA 快照 |
| 定时发布 | 每 30 秒发布到期的状态 4 文章，排除已删除及已过期文章 |
| 定时下架 | 每分钟下架已过期的状态 2 文章，同时清理错过发布窗口的已过期状态 4 文章 |
| 回收站 | 查询逻辑删除文章，单个/批量恢复为草稿；彻底删除关联评论、历史、审核及文章 |
| 看板 | 4 项指标、7/30 天发布趋势补零、分类占比、热门文章 Top 10；原生 Canvas/CSS |

## 与 A/B/C 的契约

- **A：**沿用 Session 登录、`Result`/`PageResult`、`@RequiresPerm`、`@Log`、现有菜单权限。所有 D 后台接口经实际 Spring AOP 与拦截器验证；页面按钮按同一权限显隐。
- **B：**使用现有文章表状态：0 草稿、1 待审核、2 已发布、3 驳回、4 定时待发、5 下架；不修改 B 的服务或 Mapper。D 定时更新与恢复操作递增 `version`，防止旧编辑数据覆盖新状态。恢复时清空发布时间及过期时间，需重新提交审核。
- **C：**评论返回 `data.records`，兼容 C 详情页已有 GET 挂载脚本；发表接口接收 `articleId/parentId/nickname/content`，回复任何层级最终归入主评论的二级回复。文章未发布、已回收或分类禁用时，D 拒绝公开评论读写。
- **表：**复用 `cms_comment`、`cms_sensitive_word`、`cms_article`、`cms_category`、`cms_article_history`、`cms_audit_record`；无需新建生产表或调整公共数据库脚本。
- **文件及媒资：**永久删除仅清理文章依赖行，不删除 C 的素材记录或上传文件。

### 保留的页面接入边界

为了遵守不修改其他人代码的约束，以下两处没有直接改动：

1. A 已占用 `/admin/dashboard` 和 `admin/dashboard.jsp`。D 完整看板独立位于 **`/admin/interact/dashboard`**，D 页面顶部可直接进入。若要替换默认首页，由首页维护者决定接入；不要再注册重复路由。
2. C 详情页原有脚本只渲染主评论列表，没有发表表单。D 提供完整评论页 **`/portal/comments?articleId=文章ID`** 和可复用 **`static/interact/comments.js`**。C 维护者可用此脚本替换详情页原有评论脚本，沿用 `#cms-comment-mount[data-article-id]`，并引入 `static/interact/interact.css`；不要同时运行两套评论渲染脚本。也可只新增一个指向独立评论页的链接。

因此，后端 A/B/C/D 链路已经完成隔离验证；默认首页切换及门户详情页内完整评论表单的入口仍需相应页面维护者接入，不能据此宣称原首页/详情页已被替换。

## API

所有后台请求需要先登录，返回统一 `{code,msg,data}`。

| 方法与路径 | 权限 / 用途 |
| --- | --- |
| GET `/api/portal/comments?articleId=1&pageNum=1&pageSize=10` | 公开；主评论分页与二级回复 |
| POST `/api/portal/comments` | 公开；`{articleId:1,parentId:0,nickname:"访客",content:"留言"}` |
| GET `/api/admin/comments` | `cms:comment:list`；keyword/articleId/status/pageNum/pageSize |
| PUT `/api/admin/comments/{id}/status` | `cms:comment:manage`；`{status:0}`，同时支持 PUT `/{id}` |
| DELETE `/api/admin/comments/{id}` | `cms:comment:manage`；删除主评论同时删除回复 |
| GET `/api/admin/sensitive` | `cms:sensitive:list`；keyword/pageNum/pageSize |
| POST `/api/admin/sensitive` | `cms:sensitive:manage`；`{word:"广告",strategy:1,replaceChar:"***"}` |
| PUT/DELETE `/api/admin/sensitive/{id}` | `cms:sensitive:manage`；修改/删除 |
| POST `/api/admin/sensitive/import` | `cms:sensitive:manage`；`{words:[{word:"广告",strategy:1,replaceChar:"***"}]}` |
| GET `/api/admin/recycle/articles` | `cms:recycle:list`；keyword/pageNum/pageSize |
| POST `/api/admin/recycle/articles/restore` | `cms:recycle:manage`；`{ids:[1,2]}`，单条传一个 ID |
| DELETE `/api/admin/recycle/articles/permanent` | `cms:recycle:manage`；JSON body `{ids:[1,2]}` |
| GET `/api/admin/dashboard/stats?days=7` | `cms:dashboard:view`；days 仅 7/30 |

分页每页最多 100 条。批量回收站每次最多 100 个 ID，排序加锁；任一文章已恢复或消失时整批拒绝。主评论隐藏不会覆盖子评论自身的隐藏设置；公开列表通过主评论可见性屏蔽整棵回复树。

敏感词导入页面使用每行 `词语,策略,替换字符` 的简单三列格式，不支持列内逗号或 CSV 引号转义；接口本身使用结构化 JSON。

看板 `trend` 是当前保留文章的发布时间聚合，包含已下架文章；不是不可变的历史发布事件账本。今日评论数包含被隐藏但仍保留的评论；总浏览量不含回收站文章。分类图按分类 ID 分组，同名分类不会在 SQL 中合并。

## 验证与运行

本次验证结果：`mvn clean package` 成功，59 项单元测试与 11 项隔离集成检查全部通过；原生前端表格、词条保存/导入、评论隐藏和移动端菜单交互检查通过。看板 1440/768/390 宽度静态夹具检查无失败项；夹具不代表真实数据库运行截图。

1. 使用 JDK 17+ 执行 `mvn clean package`，覆盖原 A/B/C 与新增 D 单元测试。
2. 可使用 `src/test/scripts/interact/verify.ps1` 运行全部单元测试和隔离数据库集成检查：

```powershell
# Maven 不在 PATH 时给出 mvn.cmd 的路径；H2Jar 可指向本机 Maven 缓存中的 jar
.\src\test\scripts\interact\verify.ps1 -MavenCommand "mvn.cmd" -H2Jar "C:\path\to\h2-2.2.224.jar"
```

该脚本不修改 pom.xml；H2 依赖仅加入集成检查进程 classpath。H2 测试模式中只用 Java 别名模拟 MySQL DATE_FORMAT，不能代替真实 MySQL 的方言、时区及并发部署验证。

隔离集成检查实际加载项目 Spring DAO/Service/MVC 配置，覆盖登录权限和审计、B 新增/提交审核/发布、C 门户查询、D 评论过滤与楼中楼、显隐/删除、敏感词热更新及导入回滚、定时状态幂等、回收站与彻底删除事务回滚、并发恢复、看板聚合。

按用户最新要求，本次不操作/关闭本机 MySQL，也不启动正式服务。真实 MySQL 联调尚未执行。之后沿用项目原有数据库配置，执行 `mvn jetty:run`，登录后访问：

- `/cms/admin/cms/comments`
- `/cms/admin/cms/sensitive`
- `/cms/admin/cms/recycle`
- `/cms/admin/interact/dashboard`
- `/cms/portal/comments?articleId=实际已发布文章ID`

## 提交 PR

先确认差异只有本模块新文件，并在 `feat/module-d` 分支提交、推送；GitHub 选择 base=`main`、compare=`feat/module-d` 创建 PR，由组长审核合并。不要向 main 直接推送。

建议 PR 标题：`feat(interact): 完成 D 模块评论风控、回收站、定时任务和看板`。

前端延续项目原生技术栈；设计检查采用 Accent ladder（seed 2093396321），沿用现有字体与蓝色，新增样式仅作用于 D 页面。静态预览夹具位于工作目录外部，不含生产示例数据，也不打包到 WAR。
