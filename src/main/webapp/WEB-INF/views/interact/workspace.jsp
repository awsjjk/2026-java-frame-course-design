<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${pageTitle}"/> - Enterprise CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css">
    <link rel="stylesheet" href="${ctx}/static/interact/interact.css">
</head>
<body class="d-admin">
<div class="admin-layout">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>
    <div class="admin-main">
        <jsp:include page="/WEB-INF/views/common/topbar.jsp"/>
        <main class="admin-content d-workspace" id="d-workspace" data-screen="${interactScreen}"
              data-comment-manage="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:comment:manage')}"
              data-sensitive-manage="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:sensitive:manage')}"
              data-recycle-manage="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:recycle:manage')}">
            <button type="button" class="btn btn-default d-mobile-menu" id="d-menu" aria-expanded="false">后台菜单</button>
            <nav class="d-nav" aria-label="互动模块导航">
                <c:if test="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:dashboard:view')}"><a href="${ctx}/admin/interact/dashboard">内容看板</a></c:if>
                <c:if test="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:comment:list')}"><a href="${ctx}/admin/cms/comments">评论管理</a></c:if>
                <c:if test="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:sensitive:list')}"><a href="${ctx}/admin/cms/sensitive">敏感词库</a></c:if>
                <c:if test="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:recycle:list')}"><a href="${ctx}/admin/cms/recycle">内容回收站</a></c:if>
            </nav>
            <header class="d-heading"><h1><c:out value="${pageTitle}"/></h1><button class="btn btn-default" id="d-refresh">刷新</button></header>
            <p id="d-description" class="d-muted"></p>
            <p id="d-message" role="status" aria-live="polite"></p>
            <section id="d-body" aria-busy="true"><p>正在加载…</p></section>
        </main>
    </div>
</div>
<dialog id="d-dialog"><form id="d-form"><h2 id="d-dialog-title">编辑敏感词</h2>
    <label>敏感词<input name="word" required maxlength="100" autocomplete="off"></label>
    <label>处理策略<select name="strategy"><option value="1">替换</option><option value="2">直接拦截</option></select></label>
    <label>替换字符<input name="replaceChar" maxlength="20" value="***"></label>
    <div class="d-actions"><button type="button" class="btn btn-default" id="d-cancel">取消</button><button class="btn btn-primary" type="submit">保存词条</button></div>
</form></dialog>
<dialog id="d-import-dialog"><form id="d-import-form"><h2>批量导入敏感词</h2>
    <label>每行：词语,策略,替换字符<textarea name="words" rows="9" required placeholder="垃圾广告,1,***&#10;违禁词测试,2,***"></textarea></label>
    <p class="d-muted">每次最多 500 条。重复词会使整批导入撤销，不覆盖已有词条。</p>
    <div class="d-actions"><button class="btn btn-default" type="button" id="d-import-cancel">取消</button><button class="btn btn-primary">导入词条</button></div>
</form></dialog>
<script>window.CMS_CTX = '${ctx}';</script>
<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script src="${ctx}/static/interact/workspace.js"></script>
</body></html>
