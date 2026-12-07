<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${pageTitle}"/> - <c:out value="${siteConfig.site_name}"/></title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/portal.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/common/portal-header.jsp"/>

<main class="portal-container portal-list-page">
    <!-- 面包屑导航：首页 / 父分类 / 当前分类 -->
    <nav class="breadcrumb" aria-label="面包屑">
        <a href="${ctx}/">首页</a>
        <c:if test="${not empty breadcrumb}">
            <c:forEach var="crumb" items="${breadcrumb}">
                <span class="breadcrumb-sep">/</span>
                <c:choose>
                    <c:when test="${crumb.id == currentCategory.id}">
                        <span class="breadcrumb-current"><c:out value="${crumb.name}"/></span>
                    </c:when>
                    <c:otherwise>
                        <a href="${ctx}/portal/category/${crumb.id}"><c:out value="${crumb.name}"/></a>
                    </c:otherwise>
                </c:choose>
            </c:forEach>
        </c:if>
        <c:if test="${not empty keyword}">
            <span class="breadcrumb-sep">/</span>
            <span class="breadcrumb-current">检索“<c:out value="${keyword}"/>”</span>
        </c:if>
    </nav>

    <header class="list-head">
        <div>
            <h1 class="list-title">
                <c:choose>
                    <c:when test="${not empty currentCategory}"><c:out value="${currentCategory.name}"/></c:when>
                    <c:when test="${not empty keyword}">“<c:out value="${keyword}"/>”的检索结果</c:when>
                    <c:otherwise>全部文章</c:otherwise>
                </c:choose>
            </h1>
            <c:if test="${not empty currentCategory.description}">
                <p class="list-desc"><c:out value="${currentCategory.description}"/></p>
            </c:if>
            <p class="list-count">共 <strong><c:out value="${pageResult.total}"/></strong> 篇文章</p>
        </div>

        <!-- 子分类筛选（仅分类页展示） -->
        <c:if test="${not empty currentCategory}">
            <div class="chip-list">
                <a class="chip ${empty param.categoryId ? 'active' : ''}" href="${ctx}/portal/category/${currentCategory.id}">全部</a>
                <c:forEach var="child" items="${subCategories}">
                    <a class="chip ${param.categoryId == child.id ? 'active' : ''}"
                       href="${ctx}/portal/category/${child.id}"><c:out value="${child.name}"/></a>
                </c:forEach>
            </div>
        </c:if>
    </header>

    <!-- 排序切换：最新 / 最热（保留当前分类与关键词条件） -->
    <div class="sort-tabs">
        <c:choose>
            <c:when test="${not empty currentCategory}">
                <c:url var="latestUrl" value="/portal/category/${currentCategory.id}">
                    <c:param name="sort" value="latest"/>
                </c:url>
                <c:url var="hotUrl" value="/portal/category/${currentCategory.id}">
                    <c:param name="sort" value="hot"/>
                </c:url>
            </c:when>
            <c:otherwise>
                <c:url var="latestUrl" value="/portal/search">
                    <c:param name="keyword" value="${keyword}"/>
                    <c:param name="sort" value="latest"/>
                </c:url>
                <c:url var="hotUrl" value="/portal/search">
                    <c:param name="keyword" value="${keyword}"/>
                    <c:param name="sort" value="hot"/>
                </c:url>
            </c:otherwise>
        </c:choose>
        <a class="sort-tab ${sort == 'latest' ? 'active' : ''}" href="${fn:escapeXml(latestUrl)}">最新发布</a>
        <a class="sort-tab ${sort == 'hot' ? 'active' : ''}" href="${fn:escapeXml(hotUrl)}">最多阅读</a>
    </div>

    <!-- 文章列表 -->
    <c:choose>
        <c:when test="${not empty pageResult.records}">
            <div class="article-rows">
                <c:forEach var="article" items="${pageResult.records}">
                    <c:url var="coverUrl" value="${article.coverUrl}"/>
                    <a class="article-row" href="${ctx}/portal/article/${article.id}">
                        <c:if test="${not empty article.coverUrl}">
                            <div class="article-row-cover">
                                <img src="${fn:escapeXml(coverUrl)}" alt="<c:out value='${article.title}'/>" loading="lazy">
                            </div>
                        </c:if>
                        <div class="article-row-body">
                            <h3 class="article-row-title">
                                <c:if test="${article.isTop == 1}">
                                    <span class="badge badge-danger">置顶</span>
                                </c:if>
                                <c:out value="${article.title}"/>
                            </h3>
                            <p class="article-row-summary"><c:out value="${article.summary}"/></p>
                            <div class="article-meta">
                                <span class="badge badge-info"><c:out value="${article.categoryName}"/></span>
                                <span><c:out value="${article.authorName}"/></span>
                                <span><c:out value="${article.publishTimeText}"/></span>
                                <span>阅读 <c:out value="${article.viewCount}"/></span>
                                <c:if test="${not empty article.tags}">
                                    <span>标签：<c:out value="${article.tags}"/></span>
                                </c:if>
                            </div>
                        </div>
                    </a>
                </c:forEach>
            </div>
        </c:when>
        <c:otherwise>
            <div class="empty-state">
                <p>没有找到符合条件的文章。</p>
                <a class="btn btn-sm" href="${ctx}/">返回首页</a>
            </div>
        </c:otherwise>
    </c:choose>

    <%-- 原生服务端分页组件：pageResult 与 pageBaseUrl 由控制器放入请求域 --%>
    <jsp:include page="/WEB-INF/views/common/pagination.jsp"/>
</main>

<jsp:include page="/WEB-INF/views/common/portal-footer.jsp"/>
</body>
</html>
