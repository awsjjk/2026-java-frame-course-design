<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 企业门户顶部导航栏 --%>
<header class="portal-header">
    <div class="portal-container portal-header-inner">
        <a class="portal-logo" href="${pageContext.request.contextPath}/">
            <c:out value="${not empty siteConfig.site_name ? siteConfig.site_name : '企业级 CMS 门户'}"/>
        </a>
        <nav class="portal-nav">
            <a href="${pageContext.request.contextPath}/" class="${empty currentCategoryId ? 'active' : ''}">首页</a>
            <c:forEach var="cat" items="${navCategories}">
                <a href="${pageContext.request.contextPath}/portal/category/${cat.id}"
                   class="${currentCategoryId == cat.id ? 'active' : ''}">
                    <c:out value="${cat.name}"/>
                </a>
            </c:forEach>
        </nav>
        <form class="portal-search" action="${pageContext.request.contextPath}/portal/search" method="get">
            <input type="text" name="keyword" class="form-control form-control-inline"
                   placeholder="搜索文章..." value="<c:out value='${param.keyword}'/>">
            <button type="submit" class="btn btn-primary btn-sm">搜索</button>
            <a class="btn btn-sm" href="${pageContext.request.contextPath}/admin/login">管理后台</a>
        </form>
    </div>
</header>
<script>window.CMS_CTX = '${pageContext.request.contextPath}';</script>
