# 模块三（成员 C）设计与实现说明

> 范围：统一媒资素材库、站点与轮播/公告配置、企业门户原生 JSP 前台
> 分支：`feat/module-c`　包名：`com.cms.portal`　MyBatis XML：`src/main/resources/mapper/portal/`

## 1. 交付内容

### 1.1 后端代码（`com.cms.portal`）

```text
portal/
├── constant/
│   ├── MediaType.java              # 上传白名单枚举：后缀 + 分类型大小上限
│   └── PortalConstants.java        # 站点配置键白名单、排序标识、首页栏目条数
├── controller/
│   ├── api/
│   │   ├── MediaApiController.java     # /api/admin/media/**
│   │   ├── SiteApiController.java      # /api/admin/site/config
│   │   └── BannerApiController.java    # /api/admin/banners/**
│   └── view/
│       ├── PortalViewController.java      # 门户首页 / 分类页 / 检索页 / 详情页
│       └── PortalAdminViewController.java # 后台媒资、选图、站点配置、轮播公告页
├── dto/          # SiteConfigSaveDTO、BannerSaveDTO、BannerStatusDTO（JSR-303 校验）
├── entity/       # CmsMedia、CmsSiteConfig（既有实体复用）
├── mapper/       # CmsMediaMapper、CmsSiteConfigMapper、CmsPortalQueryMapper
├── service/      # CmsMediaService、CmsSiteConfigService、PortalQueryService 及 impl
└── vo/           # Media 系列 VO、SiteConfigVO、PortalHomeVO、PortalArticleVO 等
```

### 1.2 视图与样式

| 页面 | 路径 | 说明 |
| :--- | :--- | :--- |
| 媒资素材库 | `admin/cms/media-list.jsp` | 拖拽/点击上传、类型与分组筛选、缩略图网格、引用检测删除、批量删除 |
| 选图弹窗 | `admin/cms/media-picker.jsp` | 仅图片素材，点击回填调用页面（`window.opener.CmsMediaPicker.onSelect`） |
| 站点配置 | `admin/cms/site-config.jsp` | 按后端白名单动态渲染表单，Logo 走媒资选图 |
| 轮播与公告 | `admin/cms/banner-list.jsp` | 轮播图/公告分栏、预览、排序、启停、增删改 |
| 门户首页 | `portal/index.jsp` | 多级分类导航、原生轮播、公告条、置顶推荐、最新动态、热门 Top 10、搜索、版权 |
| 分类/检索页 | `portal/list.jsp` | 面包屑、子分类筛选、关键词检索、最新/最热排序、原生分页 |
| 文章详情 | `portal/detail.jsp` | 正文渲染、作者/栏目/时间/浏览量、上下篇导航、评论互动挂载点 |

样式均为原生 CSS3（Flex/Grid/变量），追加在 `static/css/portal.css` 与 `static/css/admin.css`；
交互为原生 ES6 `fetch`（复用 `static/js/request.js` 的 `apiGet/apiPost/apiPut/apiDelete/apiUpload`），
JSP 中无 `<% ... %>` 脚本片段，文本输出统一 `<c:out>` 转义。

## 2. 数据库与权限

- 复用 `cms_media`、`cms_site_config` 两张表，无需改表结构。
- 使用权限标识（与 `cms_init.sql` 菜单种子一致）：
  - 媒资：`cms:media:list`、`cms:media:upload`、`cms:media:delete`
  - 站点：`cms:site:config`、`cms:site:banner`
- 后台写接口均标注 `@RequiresPerm` 与 `@Log`，多表/多次写操作使用 `@Transactional(rollbackFor = Exception.class)`。

## 3. 接口清单（ApiFox 可直接联调）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| POST | `/api/admin/media/upload` | `cms:media:upload` | multipart 上传，返回 `instantUpload` 标识是否 MD5 秒传 |
| GET | `/api/admin/media/page` | `cms:media:list` | 分页检索：`fileType`、`group`、`keyword`、`pageNum`、`pageSize` |
| GET | `/api/admin/media/{id}` | `cms:media:list` | 素材详情 |
| GET | `/api/admin/media/{id}/references` | `cms:media:delete`/`list` | 引用检测（文章数、站点配置数、引用文章标题） |
| DELETE | `/api/admin/media/{id}` | `cms:media:delete` | 删除单个素材（被引用时 400 并提示引用数） |
| DELETE | `/api/admin/media/batch` | `cms:media:delete` | 批量删除，请求体为 ID 数组 |
| GET | `/api/admin/site/config` | `cms:site:config` | 站点配置项（含中文标签、控件类型） |
| PUT | `/api/admin/site/config` | `cms:site:config` | 保存站点配置，请求体 `{ "configs": { "site_name": "..." } }` |
| GET | `/api/admin/banners` | `cms:site:banner` | 轮播/公告列表：`type`、`keyword`、`status` |
| GET | `/api/admin/banners/{id}` | `cms:site:banner` | 单条详情 |
| POST | `/api/admin/banners` | `cms:site:banner` | 新增（`type=banner` 时 `configValue` 为图片地址；`notice` 时为公告正文） |
| PUT | `/api/admin/banners/{id}` | `cms:site:banner` | 编辑 |
| PUT | `/api/admin/banners/{id}/status` | `cms:site:banner` | 启停，请求体 `{ "status": 1 }` |
| DELETE | `/api/admin/banners/{id}` | `cms:site:banner` | 删除 |

门户页面（公开、服务端渲染）：

| 路径 | 说明 |
| :--- | :--- |
| `GET /` | 门户首页 |
| `GET /portal/category/{id}` | 分类列表（含子分类文章） |
| `GET /portal/search?keyword=&categoryId=&sort=&pageNum=` | 全站检索 |
| `GET /portal/article/{id}` | 文章详情（浏览量 +1） |

## 4. 关键实现说明

### 4.1 上传安全：白名单 + UUID + 日期目录

`MediaType` 枚举固化后缀白名单与大小上限（图片 10MB / PDF 20MB / MP4 100MB）。
上传时依次校验：空文件 → 后缀白名单（`jsp`、`exe`、`sh`、`svg` 等天然被拒）→ 类型对应大小上限 → 计算 MD5。
通过后以 `UUID.ext` 重命名并写入 `uploads/yyyy/MM/dd/` 日期子目录，落盘前再次 `normalize()` 校验目标路径仍位于上传根目录内，
杜绝 `../` 路径穿越；数据库中保存相对路径，对外 URL 由 `cms.upload.urlPrefix` 拼接。

### 4.2 MD5 秒传去重

先以 `Md5Util.md5Hex(InputStream)` 流式计算 MD5，再按 `file_md5` 查询 `cms_media`；
命中则直接返回已有素材的 `file_url` 并置 `instantUpload = true`，**不重复落盘、不新增记录**。
未命中才执行物理写入与 `insert`，因此同一文件重复上传只占一份磁盘空间。

### 4.3 引用检测删除

删除前执行两条自定义 SQL（`mapper/portal/CmsMediaMapper.xml`）：

1. 文章引用：`cover_url = url OR content LIKE '%url%'`（统计 `cms_article`，**不排除回收站文章**，
   避免恢复回收站文章后封面破图）；
2. 站点配置引用：`type IN ('site','banner') AND config_value = url`（Logo、轮播图）。

存在引用时抛出业务异常并返回引用数量与前 5 篇文章标题；批量删除采用“先整体检测、再统一删除”，
任一素材被引用则整批拒绝，保证批量操作原子性。删除成功后同步清理磁盘文件（仍限定在上传根目录内）。

### 4.4 站点配置键白名单

`cms_site_config` 为单表多类型设计。站点配置的键限定在
`site_name / site_logo / site_description / site_copyright / site_icp / site_keywords` 白名单内，
接口收到白名单外的键直接 400，防止被利用写入任意配置项；保存采用“存在即更新、不存在则插入”的 upsert。
图片类配置（Logo、轮播图）只接受站内 `/` 开头路径或 `http(s)` 绝对地址，阻止 `javascript:` 等危险协议；
公告正文入库前经 `XssUtil.stripHtml` 去除 HTML 标签。

### 4.5 门户查询：消除 N+1、减少大字段 I/O

`CmsPortalQueryMapper.xml` 统一维护可见性条件（SQL 片段复用）：
`is_deleted = 0`、`status = 2`、分类 `status = 1`、`publish_time <= NOW()`、未过期。

- **分类导航**：1 条 SQL拉取全部启用分类，Service 层以 `Map<Long, Node>` 在内存 O(N) 组装无限级树，无递归查库。
- **文章列表**：`LEFT JOIN cms_category / sys_user` 一次带出分类名与作者昵称（`1 条列表 SQL + 1 条 COUNT SQL`），
  且列表列中**不包含 `content` LONGTEXT**。
- **分类筛选含子分类**：一次拉取全量分类后在内存 BFS 求子树 ID 集合，再以 `IN` 传入，避免逐层查库。
- **排序**：由后端 `<choose>` 白名单决定 `ORDER BY`（`latest / hot / top`），不接受前端拼接排序字段，杜绝 SQL 注入。
- **详情浏览量**：`UPDATE cms_article SET view_count = view_count + 1` 原子自增，避免“先查后写”的并发丢失；
  上下篇以 `(publish_time, id)` 复合条件定位，同一发布时间下结果稳定。

### 4.6 门户视图渲染

- 门户页面为服务端渲染，`portal-header.jsp` / `portal-footer.jsp` 复用既有公共片段；
  图片 URL 统一通过 `<c:url value="...">` 处理（站内相对路径自动补上下文，外部 http 地址原样输出），
  再经 `fn:escapeXml` 输出，兼顾多部署上下文与 XSS 防护。
- 轮播为原生 CSS + ES6 定时切换（悬停暂停、圆点与左右箭头），无任何第三方组件。
- 详情页正文为模块二入库前经 Jsoup 清洗的富文本，故以 `escapeXml="false"` 渲染；其余文本一律 `<c:out>`。
- 详情页底部提供评论互动挂载点（`#cms-comment-mount`），由模块四通过 `/api/portal/comments` 接入；
  接口未就绪时静默降级，不影响页面。

## 5. 公共底座的一处必要修复

`GlobalExceptionHandler` 原先对页面请求采用“`response.setStatus(code)` + 转发 `error/*.jsp` 视图”。
在 Tomcat 9 下，该状态会被容器视为需要错误分派的错误状态：视图渲染已提交响应后容器再次尝试错误页分派，
最终把 403/404 覆盖为 HTTP 500（页面内容正确但状态码错误）。
现改为：写入 `errorCode`/`errorMsg` 请求属性后调用 `response.sendError(code, msg)`，
交由 `web.xml` 的 `<error-page>` 渲染对应错误页。API/Ajax 请求仍返回原 JSON 结构，行为不变。

## 6. 验证记录

| 验证项 | 方式 | 结果 |
| :--- | :--- | :--- |
| 单元测试 | `mvn test` | 31 项通过（新增 22 项：白名单、分类树、Mapper XML 契约、上传校验） |
| JSP 编译 | Tomcat 9 Jasper `JspC -compile` 全量编译 22 个 JSP | 0 错误 |
| 接口与页面 | 临时 MySQL 8.0 实例 + Tomcat 9 部署，55 项端到端断言 | 全部通过 |
| 端到端覆盖 | 登录、站点配置读写、上传/秒传/落盘、非法后缀拒绝、媒资分页过滤、轮播增改停启删、公告清洗、首页/分类/检索/详情渲染、草稿与过期与禁用分类隐藏、浏览量 +1、引用检测与删除拦截、后台页面路由、AOP 403 权限隔离、未登录重定向 | 55/55 |

> 端到端测试使用独立临时数据库与独立 `CATALINA_BASE`，未改动本机既有 MySQL 实例与仓库文件。

## 7. 与其他模块的衔接

- **模块二（内容）**：门户只读 `cms_article` / `cms_category`，文章写入、审核与富文本清洗仍归模块二；
  门户查询不依赖模块二的 Service，模块二上线后无需改动模块三。
- **模块四（互动）**：详情页预留 `#cms-comment-mount` 挂载点与 `data-article-id`，评论组件按此接入。
- **前端分支**：新增样式以追加方式写入 `portal.css`、`admin.css`，未改动既有类名与结构，降低合并冲突。
