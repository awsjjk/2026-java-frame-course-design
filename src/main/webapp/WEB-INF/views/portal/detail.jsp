<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="description" content="<c:out value='${article.summary}'/>">
    <title><c:out value="${article.title}"/> - <c:out value="${siteConfig.site_name}"/></title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/portal.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/common/portal-header.jsp"/>

<main class="portal-container portal-detail-page">
    <nav class="breadcrumb" aria-label="面包屑">
        <a href="${ctx}/">首页</a>
        <span class="breadcrumb-sep">/</span>
        <a href="${ctx}/portal/category/${article.categoryId}"><c:out value="${article.categoryName}"/></a>
        <span class="breadcrumb-sep">/</span>
        <span class="breadcrumb-current">正文</span>
    </nav>

    <article class="panel detail-panel">
        <header class="detail-head">
            <h1 class="detail-title"><c:out value="${article.title}"/></h1>
            <div class="detail-meta">
                <span>作者：<c:out value="${article.authorName}"/></span>
                <span>发布时间：<c:out value="${article.publishTimeText}"/></span>
                <span>阅读量：<c:out value="${article.viewCount}"/></span>
                <span>栏目：<a href="${ctx}/portal/category/${article.categoryId}"><c:out value="${article.categoryName}"/></a></span>
            </div>
            <c:if test="${not empty article.summary}">
                <p class="detail-summary"><c:out value="${article.summary}"/></p>
            </c:if>
        </header>

        <%--
          正文由模块二在入库前统一经 Jsoup 白名单清洗（XssUtil.cleanRichHtml），
          因此这里以 escapeXml="false" 渲染安全 HTML，而非转义输出。
        --%>
        <div class="detail-content">
            <c:out value="${article.content}" escapeXml="false"/>
        </div>

        <c:if test="${not empty article.tags}">
            <div class="detail-tags">
                <span>标签：</span>
                <c:forEach var="tag" items="${fn:split(article.tags, ',')}">
                    <c:if test="${not empty fn:trim(tag)}">
                        <span class="chip"><c:out value="${fn:trim(tag)}"/></span>
                    </c:if>
                </c:forEach>
            </div>
        </c:if>

        <!-- 上一篇 / 下一篇导航 -->
        <nav class="detail-nav">
            <div class="detail-nav-item">
                <c:choose>
                    <c:when test="${not empty article.prevArticle}">
                        <span class="detail-nav-label">上一篇</span>
                        <a href="${ctx}/portal/article/${article.prevArticle.id}"><c:out value="${article.prevArticle.title}"/></a>
                    </c:when>
                    <c:otherwise>
                        <span class="detail-nav-label">上一篇</span>
                        <span class="detail-nav-empty">已经是第一篇</span>
                    </c:otherwise>
                </c:choose>
            </div>
            <div class="detail-nav-item next">
                <c:choose>
                    <c:when test="${not empty article.nextArticle}">
                        <span class="detail-nav-label">下一篇</span>
                        <a href="${ctx}/portal/article/${article.nextArticle.id}"><c:out value="${article.nextArticle.title}"/></a>
                    </c:when>
                    <c:otherwise>
                        <span class="detail-nav-label">下一篇</span>
                        <span class="detail-nav-empty">已经是最后一篇</span>
                    </c:otherwise>
                </c:choose>
            </div>
        </nav>
    </article>

    <%--
      评论互动区挂载点：详情页负责提供文章上下文与容器，
      评论列表与发表能力由模块四（互动与回收）通过 /api/portal/comments 接入。
      以下脚本做“有则渲染、无则静默隐藏”的优雅降级，保证模块四未上线时页面不报错。
    --%>
    <section class="panel comment-panel" id="cms-comment-section">
        <div class="panel-head">
            <h2 class="panel-title">评论互动</h2>
        </div>
        <div id="cms-comment-mount" data-article-id="${article.id}">
            <p class="comment-empty" id="cms-comment-empty">暂无评论，欢迎留言讨论。</p>
            <ul class="comment-list" id="cms-comment-list" hidden></ul>
        </div>
    </section>
</main>

<jsp:include page="/WEB-INF/views/common/portal-footer.jsp"/>

<script>
    (function () {
        'use strict';
        var mount = document.getElementById('cms-comment-mount');
        var listEl = document.getElementById('cms-comment-list');
        var emptyEl = document.getElementById('cms-comment-empty');
        if (!mount || !listEl) {
            return;
        }
        var articleId = mount.getAttribute('data-article-id');
        fetch(window.CMS_CTX + '/api/portal/comments?articleId=' + encodeURIComponent(articleId), {
            method: 'GET',
            credentials: 'same-origin',
            headers: { 'Accept': 'application/json' }
        }).then(function (response) {
            return response.ok ? response.json() : null;
        }).then(function (result) {
            if (!result || result.code !== 200 || !result.data) {
                return;
            }
            var items = Array.isArray(result.data) ? result.data : (result.data.records || result.data.list || []);
            if (!items.length) {
                return;
            }
            emptyEl.hidden = true;
            listEl.hidden = false;
            items.forEach(function (item) {
                var li = document.createElement('li');
                li.className = 'comment-item';
                var nick = document.createElement('strong');
                nick.textContent = item.nickname || '匿名访客';
                var time = document.createElement('span');
                time.className = 'comment-time';
                time.textContent = item.createTime || '';
                var body = document.createElement('p');
                body.className = 'comment-body';
                body.textContent = item.content || '';
                li.appendChild(nick);
                li.appendChild(time);
                li.appendChild(body);
                listEl.appendChild(li);
            });
        }).catch(function () {
            // 互动模块接口尚未就绪时静默降级
        });
    })();
</script>
</body>
</html>
