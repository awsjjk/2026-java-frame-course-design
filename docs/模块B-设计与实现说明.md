# 模块二（成员 B）设计与实现说明

> 分支：`feat/module-b`　包名：`com.cms.content`　XML：`src/main/resources/mapper/content/`
> 对应《需求规格说明书》第 3.2 节「内容分类与文章采编」、第 4.3 节「审核流程」。

## 1. 交付内容

### 1.1 后端代码（`com.cms.content`，25 个 Java 文件）

| 分层 | 文件 | 说明 |
| :--- | :--- | :--- |
| Mapper | `CmsCategoryMapper` | 分类全量排序查询、同级重名校验、子分类计数、关联文章计数 |
| | `CmsArticleMapper` | 文章多条件分页（联表分类名 / 作者名）、详情、待审核分页、按状态批量更新 |
| | `CmsArticleHistoryMapper` | 历史版本列表、当前最大版本号 |
| | `CmsAuditRecordMapper` | 审核时间线（联表审核人昵称） |
| VO | `CategoryVO` | 树节点，携带 `children` 子节点集合 |
| | `ArticleVO` / `ArticleDetailVO` | 列表字段与正文字段分离，列表查询不查 `content` 大字段 |
| | `ArticleHistoryVO` / `AuditRecordVO` | 版本快照与审核记录 |
| DTO | `CategorySaveDTO` / `CategoryStatusDTO` | 分类保存、启停，JSR-303 校验 |
| | `ArticleSaveDTO` | 文章保存，含 `version` 乐观锁字段 |
| | `BatchIdsDTO` / `AuditPassDTO` / `AuditRejectDTO` | 批量操作、审核通过（可选定时）、审核驳回 |
| Service | `CategoryService` + `CategoryServiceImpl` | 分类树的增删改查、循环层级保护、删除保护 |
| | `ArticleService` + `ArticleServiceImpl` | 文章增删改查、提交审核、批量发布 / 下架 / 删除、历史版本与回滚 |
| | `ArticleAuditService` + `ArticleAuditServiceImpl` | 审核台分页、审核详情、审核时间线、通过 / 驳回 |
| Controller | `CategoryApiController` | `/api/admin/categories` |
| | `ArticleApiController` | `/api/admin/articles` |
| | `ArticleAuditApiController` | `/api/admin/audits` |
| | `ContentAdminViewController` | `/admin/cms/**` 页面路由 |

### 1.2 MyBatis XML（4 个）

`mapper/content/CmsCategoryMapper.xml`、`CmsArticleMapper.xml`、`CmsArticleHistoryMapper.xml`、`CmsAuditRecordMapper.xml`。

### 1.3 原生 JSP（6 个，`/WEB-INF/views/admin/cms/`）

| 页面 | 路由 | 说明 |
| :--- | :--- | :--- |
| `category-list.jsp` | `/admin/cms/categories` | 无限级分类树表格，缩进展示层级，行内编辑 / 启停 / 删除 |
| `article-list.jsp` | `/admin/cms/articles` | 多条件检索、复选框批量操作、原生分页器 |
| `article-edit.jsp` | `/admin/cms/articles/edit` | 新建 / 编辑，原生 `contenteditable` 富文本框 + 工具栏 |
| `article-history.jsp` | `/admin/cms/articles/history` | 版本列表、版本预览、一键回滚 |
| `audit-list.jsp` | `/admin/cms/audits` | 待审核队列，按提交时间升序 |
| `audit-detail.jsp` | `/admin/cms/audits/{articleId}` | 正文预览、审核时间线、通过（可选定时）/ 驳回 |

页面全部使用 `request.js` 的 `apiGet/apiPost/apiPut/apiDelete` 与 `admin.js` 的 `CmsAdmin.*`，未引入任何第三方前端框架，JSP 中无 `<% %>` 脚本片段。

## 2. 数据库与权限

### 2.1 涉及表

| 表 | 用途 | 关键字段 |
| :--- | :--- | :--- |
| `cms_category` | 内容分类（无限级） | `parent_id`（0 表示顶级）、`sort_order`、`status` |
| `cms_article` | 文章主表 | `status`（0 草稿 / 1 待审核 / 2 已发布 / 3 已驳回 / 4 定时待发 / 5 已下架）、`version`（乐观锁）、`is_deleted`（逻辑删除）、`publish_time`、`expire_time` |
| `cms_article_history` | 文章历史版本 | `version_num` 自增、`content` 全文快照 |
| `cms_audit_record` | 审核记录 | `audit_result`（1 通过 / 0 驳回）、`remark` |

### 2.2 权限标识

| 标识 | 说明 |
| :--- | :--- |
| `cms:category:list` | 查看分类 |
| `cms:category:add` / `edit` / `status` / `delete` | 分类增改、启停、删除 |
| `cms:article:list` / `add` / `edit` / `delete` | 文章查看、新增、编辑、删除 |
| `cms:article:batch` | 批量发布 / 下架 / 删除 |
| `cms:article:audit` | 进入审核台并执行审核 |

接口层用 `@RequiresPerm` 声明，写操作同时挂 `@Log(module = "内容管理", action = "...")` 落操作日志；Service 层再校验一次数据归属，防止越权调用。

## 3. 接口清单（ApiFox 可直接联调）

统一前缀 `/api/admin`，除登录外均需 Session；返回体 `{ code, msg, data }`，分页 `data = { total, pageNum, pageSize, pages, records }`。

### 3.1 分类

| 方法 | 路径 | 权限 | 入参 |
| :--- | :--- | :--- | :--- |
| GET | `/categories?onlyEnabled=false` | `cms:category:list` | 是否只返回启用分类 |
| POST | `/categories` | `cms:category:add` | `{ name, parentId, description, sortOrder, status }` |
| PUT | `/categories/{id}` | `cms:category:edit` | 同上 |
| PUT | `/categories/{id}/status` | `cms:category:status` | `{ status: 0/1 }` |
| DELETE | `/categories/{id}` | `cms:category:delete` | — |

### 3.2 文章

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/articles` | `cms:article:list` | 分页参数：`pageNum, pageSize, keyword, categoryId, status, isTop, startTime, endTime, sortField, sortDir` |
| GET | `/articles/{id}` | `cms:article:list` | 详情，含正文与 `version` |
| POST | `/articles` | `cms:article:add` | 新建草稿，返回文章 ID |
| PUT | `/articles/{id}` | `cms:article:edit` | 必须回传 `version` |
| DELETE | `/articles/{id}` | `cms:article:delete` | 逻辑删除进回收站 |
| PUT | `/articles/{id}/submit` | `cms:article:edit` | 草稿 / 驳回 → 待审核 |
| POST | `/articles/batch-publish` | `cms:article:batch` | `{ ids: [] }`，需审核权 |
| POST | `/articles/batch-offline` | `cms:article:batch` | 只处理已发布 / 定时待发 |
| POST | `/articles/batch-delete` | `cms:article:batch` | 逻辑删除 |
| GET | `/articles/{id}/histories` | `cms:article:list` | 历史版本列表（不含正文） |
| GET | `/articles/{id}/histories/{historyId}` | `cms:article:list` | 单个版本详情（含正文） |
| PUT | `/articles/{id}/rollback/{historyId}` | `cms:article:edit` | 回滚到指定版本 |

### 3.3 审核

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| GET | `/audits` | `cms:article:audit` | 待审核分页，`keyword` 模糊匹配 |
| GET | `/audits/{articleId}` | `cms:article:audit` | 审核详情 |
| GET | `/audits/{articleId}/records` | `cms:article:audit` | 审核时间线 |
| PUT | `/audits/{articleId}/pass` | `cms:article:audit` | `{ publishTime }`，留空立即发布 |
| PUT | `/audits/{articleId}/reject` | `cms:article:audit` | `{ remark }`，5~500 字 |

日期时间统一格式 `yyyy-MM-dd HH:mm:ss`（与 `JacksonObjectMapperFactory` 保持一致）。

## 4. 关键实现说明

### 4.1 分类树：单次查询 + 内存组装，避免 N+1

分类无论多少层级，`selectAllOrdered()` 始终只发一条 SQL，把结果装进 `LinkedHashMap<Long, CategoryVO>`，再遍历一次按 `parentId` 挂到父节点下，整体 O(N)：

```java
Map<Long, CategoryVO> index = new LinkedHashMap<>(all.size());
for (CmsCategory category : all) {
    index.put(category.getId(), toVO(category));
}
for (CategoryVO node : index.values()) {
    Long parentId = node.getParentId() == null ? ROOT_PARENT_ID : node.getParentId();
    CategoryVO parent = index.get(parentId);
    if (parent == null || parentId == ROOT_PARENT_ID) {
        roots.add(node);
    } else {
        parent.getChildren().add(node);
    }
}
```

门户导航、文章编辑下拉复用同一方法，传 `onlyEnabled = true` 即只返回启用分类。

### 4.2 循环层级保护

编辑分类时若把父节点设成自己的子孙，会让树在渲染时无限递归。`updateCategory` 先按 `parentId` 建子节点索引，用显式栈做 DFS 收集全部子孙 ID：

```java
Set<Long> descendants = collectDescendantIds(id);
if (descendants.contains(parentId)) {
    throw new BusinessException("不能将父分类设置为该分类的子孙节点，否则会形成循环层级");
}
```

栈里用 `Set` 去重，即使历史数据已存在脏链也不会死循环。

### 4.3 删除保护：先看子分类，再看文章

```
子分类数 > 0 → 拒绝，提示先迁移
关联文章数 > 0（含回收站）→ 拒绝，提示先迁移
```

`countArticlesIncludingDeleted` 刻意不加 `is_deleted` 过滤：回收站文章仍通过外键指向该分类，一旦删除分类，模块四的回收站还原就会挂空，因此宁可拦住。

### 4.4 乐观锁：`version` 参与 UPDATE 条件，冲突返回 409

实体 `CmsArticle.version` 标了 `@Version`，`MybatisPlusConfig` 注册了 `OptimisticLockerInnerInterceptor`。更新时实体必须带上版本号：

```java
int rows = cmsArticleMapper.updateById(update);
if (rows == 0) {
    throw new OptimisticLockException("文章已被他人修改，请刷新页面后重新编辑");
}
```

`OptimisticLockException` 继承 `BusinessException` 且 `code = 409`，前端 `request.js` 对 409 单独提示「数据已被他人修改」，编辑页保留用户输入，刷新即可基于新版本重提交。

版本号缺失时直接拒绝，避免绕过乐观锁（`@Version` 在 `version` 为 null 时不会拼 WHERE 条件）：

```java
if (dto.getVersion() == null) {
    throw new BusinessException("缺少版本号，请刷新页面后重试");
}
```

### 4.5 状态机：已发布文章被编辑后自动回落待审核

审核流的意义在于「发布出去的内容一定经过审核」。若允许发布态直接改正文，审核就成了摆设。因此 `updateArticle` 按当前状态分流：

| 当前状态 | 编辑后 |
| :--- | :--- |
| 0 草稿 / 3 已驳回 | 保持草稿（驳回的改为草稿，作者改完重新提交） |
| 2 已发布 / 4 定时待发 / 5 已下架 | 转 1 待审核，并清空 `publish_time` |
| 1 待审核 | 拒绝编辑，提示等待审核结束 |

```java
boolean needReAudit = existing.getStatus() != null
        && (existing.getStatus() == ArticleStatusEnum.PUBLISHED.getCode()
        || existing.getStatus() == ArticleStatusEnum.SCHEDULED.getCode()
        || existing.getStatus() == ArticleStatusEnum.OFFLINE.getCode());
```

批量发布走 `batchUpdateStatus` 直接改状态，不碰 `version`——批量操作面向的是审核结果，不涉及正文并发编辑。

### 4.6 审核通过：立即发布与定时待发二选一

```java
LocalDateTime now = LocalDateTime.now();
boolean scheduled = publishTime != null && publishTime.isAfter(now);
Integer targetStatus = scheduled
        ? ArticleStatusEnum.SCHEDULED.getCode()
        : ArticleStatusEnum.PUBLISHED.getCode();
LocalDateTime effectivePublishTime = scheduled ? publishTime : now;
```

状态置 4 后由模块四的定时任务扫描（`status = 4 AND publish_time <= NOW()`）自动上线，避免引入第二套调度逻辑。

审核动作写两条数据：`cms_audit_record`（时间线）与 `cms_article_history`（版本快照），保证事后可追溯「谁在什么时候以什么理由通过了哪一版正文」。

### 4.7 历史版本：快照式登记 + 回滚

每次保存、提交审核、审核处理、回滚都登记一条 `cms_article_history`，版本号在事务内取 `MAX(version_num) + 1`：

```java
Integer maxVersion = cmsArticleHistoryMapper.selectMaxVersionNum(articleId);
int nextVersion = (maxVersion == null ? 0 : maxVersion) + 1;
```

回滚把选中快照的标题、摘要、封面、正文写回主表，同时把 `version` 取当前值（不是快照里的旧版本号），并把状态降级：

- 当前是已发布 / 定时待发 → 转待审核（正文已变，必须重新审）
- 其余状态 → 转草稿

### 4.8 数据隔离：非特权用户只能操作自己的文章

```java
private void assertOwnership(CmsArticle article) {
    if (!isPrivileged(SessionUtil.getLoginUser())) {
        Long currentUserId = SessionUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(article.getAuthorId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人署名的文章");
        }
    }
}
```

`isPrivileged` = 角色含 `admin` / `chief_editor`，或权限含 `cms:article:audit`。同一判据同时用于列表查询（普通编辑的 `authorId` 条件固定为自己，无法通过改 URL 参数越权）、批量操作（逐条过滤后只处理自己的）。

### 4.9 动态排序：白名单而非字符串拼接

```java
private static final Map<String, String> SORTABLE_COLUMNS = ... // publishTime → a.publish_time 等 5 项
String orderBy = OrderByUtil.buildSafeOrderBy(sortField, sortDir, SORTABLE_COLUMNS, DEFAULT_ORDER_BY);
```

XML 里是 `${orderBy}`，安全性完全由白名单保证：未命中的字段回退默认排序，`sortDir` 只认 `asc`，其余一律 `DESC`。

### 4.10 分类筛选自动包含子分类

前端选中「技术资讯」时，其下「后端开发 → Spring 生态」的文章也要出现在结果里。实现上先收集子孙 ID 再 `IN`：

```java
List<Long> categoryIds = resolveCategoryIds(categoryId); // 栈 DFS 收集自身 + 全部子孙
```

`resolveCategoryIds` 复用一次 `selectAllOrdered()`，不额外查库。

### 4.11 富文本的入库清洗

正文由 `contenteditable` 提交，属于不可信 HTML。入库前统一过 `XssUtil.cleanRichHtml`（jsoup 白名单），非法标签与事件属性被剔除，避免存储型 XSS 在门户侧渲染时执行。

### 4.12 参数类型错误返回 400 而非 500

`startTime=bad-date`、`/articles/abc` 这类请求原本会落到全局兜底处理器返回 500。在两个 Controller 内加了局部 `@ExceptionHandler(MethodArgumentTypeMismatchException.class)` + `@ResponseStatus(BAD_REQUEST)`，返回：

```json
{ "code": 400, "msg": "查询参数 [startTime] 格式不正确", "data": null }
```

局部处理器优先级高于 `@ControllerAdvice`，不改动公共底座。

## 5. 公共底座的一处必要修复

无。模块二只使用公共底座现有能力（`Result` / `PageResult` / `BusinessException` / `OptimisticLockException` / `@RequiresPerm` / `@Log` / `SessionUtil` / `OrderByUtil` / `XssUtil` / `CmsMetaObjectHandler`），未改动 `com.cms.common`、`spring-dao.xml`、`spring-mvc.xml` 中的任何一行。

## 6. 验证记录

### 6.1 单元测试（10 个用例，全部打桩，不连数据库）

`src/test/java/com/cms/content/ModuleBContentTest.java`：

| 用例 | 验证点 |
| :--- | :--- |
| `testCategoryTreeAssembly` | 4 节点 3 层树正确挂载 |
| `testOnlyEnabledTreeFiltersDisabled` | `onlyEnabled=true` 过滤停用分类 |
| `testDeleteCategoryRejectedWhenArticlesExist` | 关联文章存在时拒绝删除 |
| `testUpdateArticleDetectsOptimisticLockConflict` | `updateById` 返回 0 抛 `OptimisticLockException` |
| `testUpdateArticleRejectsWhenVersionMissing` | 缺版本号拒绝更新 |
| `testUpdateArticleForbiddenForOthersArticle` | 越权编辑被拦截 |
| `testPassWithFuturePublishTimeSchedules` | 未来时间 → 状态 4 |
| `testPassWithoutPublishTimePublishesImmediately` | 留空 → 状态 2 |
| `testRejectRequiresRemark` | 空驳回理由被拒 |
| `testAuditForbiddenWithoutPerm` | 无审核权访问审核台被拒 |

`mvn clean package`：**Tests run: 44, Failures: 0, Errors: 0**（模块二 10 + 其余模块 34），BUILD SUCCESS。

### 6.2 真机联调（MySQL 8.0 + Tomcat 9 + JDK 21，`docs/sql/cms_init.sql` 初始化）

| 场景 | 结果 |
| :--- | :--- |
| 三级分类创建（技术资讯 → 后端开发 → Spring 生态） | 200，树查询层级正确 |
| 同级重名创建 | 400「同一父分类下已存在名为 [后端开发] 的分类」 |
| editor 建文章、编辑保存 | 200，`version` 1 → 2 |
| 用旧 `version` 再次保存 | **409**「文章已被他人修改，请刷新页面后重新编辑」 |
| editor 访问 `/api/admin/audits` | **403**「权限不足，需要权限: cms:article:audit」 |
| 提交审核 → chief 通过 | 状态 1 → 2，`publish_time` 写入当前时间 |
| 提交审核 → chief 驳回 | 状态 → 3，时间线记录审核人「张主编」与驳回理由 |
| 驳回后编辑 | 状态回落 0 草稿 |
| 指定未来时间审核通过 | 状态 → 4，`publish_time` 为未来时间 |
| 定时待发批量下架 | 状态 → 5 |
| 批量发布（chief） | 状态 → 2 |
| 批量发布（editor） | **403** |
| 删除有子分类的分类 | **400**「该分类下还有 2 个子分类」 |
| 父分类筛选（`categoryId=6`） | 命中子分类下的文章，`total=1` |
| 关键词 / 状态 / 时间范围 / 排序筛选 | 均 200，结果正确 |
| 排序字段注入 `sortField=id;DROP TABLE ...` | 200，回退默认排序，表未被破坏 |
| 非法日期 `startTime=bad-date` | **400**「查询参数 [startTime] 格式不正确」 |
| 未登录访问 `/api/admin/articles` | **401** |
| 6 个后台 JSP 页面（分类 / 列表 / 编辑 / 历史 / 审核台 / 审核详情） | 全部 200 正常渲染 |

## 7. 与其他模块的衔接

| 模块 | 衔接方式 |
| :--- | :--- |
| 模块一（账号权限） | `SessionUtil` 取登录态与权限集合；`@RequiresPerm` 由 AOP 切面校验；`@Log` 写 `sys_oper_log`；`CmsMetaObjectHandler` 自动填充 `create_by` / `update_by` / `create_time` / `update_time` |
| 模块三（门户） | 门户分类导航与文章详情复用 `cms_category` / `cms_article`，只读取 `status = 2` 且 `publish_time <= NOW()` 且未过期（`expire_time IS NULL OR expire_time > NOW()`）且 `is_deleted = 0` 的数据；本模块的审核结果直接决定门户可见性 |
| 模块四（互动与回收站） | 回收站从 `is_deleted = 1` 的文章中读取并支持还原；定时任务扫描 `status = 4 AND publish_time <= NOW()` 自动转 2；评论外键指向 `cms_article.id`，删除为逻辑删除保证评论不悬空 |
