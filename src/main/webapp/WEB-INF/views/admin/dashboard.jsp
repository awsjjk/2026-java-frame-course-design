<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>数据看板 - Enterprise CMS</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>
    <div class="admin-main">
        <jsp:include page="/WEB-INF/views/common/topbar.jsp"/>
        <main class="admin-content">
            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">欢迎回来，<c:out value="${sessionScope.CMS_LOGIN_USER.nickname}"/></h2>
                    <span class="badge badge-info">部门：<c:out value="${not empty sessionScope.CMS_LOGIN_USER.deptName ? sessionScope.CMS_LOGIN_USER.deptName : '未分配'}"/></span>
                </div>
                <p style="margin:0 0 12px;color:var(--text-muted);">
                    当前登录账号：<strong><c:out value="${sessionScope.CMS_LOGIN_USER.username}"/></strong>，
                    已拥有 <strong><c:out value="${fn:length(sessionScope.CMS_USER_PERMS)}"/></strong> 项细粒度接口权限，
                    左侧菜单栏已依据您的 RBAC 角色动态渲染。
                </p>
                <div class="action-btns">
                    <c:forEach var="rk" items="${sessionScope.CMS_LOGIN_USER.roleKeys}">
                        <span class="badge badge-success">角色标识：<c:out value="${rk}"/></span>
                    </c:forEach>
                </div>
            </div>

            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-label">RBAC 安全底座</div>
                    <div class="stat-value" style="font-size:20px;color:var(--success);">运行正常</div>
                    <div style="margin-top:6px;font-size:12px;color:var(--text-muted);">登录拦截器 + Spring AOP 权限校验已生效</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">当前会话权限数</div>
                    <div class="stat-value"><c:out value="${fn:length(sessionScope.CMS_USER_PERMS)}"/></div>
                    <div style="margin-top:6px;font-size:12px;color:var(--text-muted);">已同步至 Session 与按钮显隐控制</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">可见导航分组</div>
                    <div class="stat-value"><c:out value="${fn:length(sessionScope.CMS_USER_MENUS)}"/></div>
                    <div style="margin-top:6px;font-size:12px;color:var(--text-muted);">一次查询内存建树（零 N+1）</div>
                </div>
            </div>

            <c:if test="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('sys:user:list')}">
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">系统安全管理快捷入口（模块一）</h3>
                    </div>
                    <div class="action-btns">
                        <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/sys/users">用户管理</a>
                        <a class="btn" href="${pageContext.request.contextPath}/admin/sys/roles">角色与权限分配</a>
                        <a class="btn" href="${pageContext.request.contextPath}/admin/sys/menus">菜单权限树</a>
                        <a class="btn" href="${pageContext.request.contextPath}/admin/sys/operlogs">操作审计日志</a>
                    </div>
                </div>
            </c:if>
        </main>
    </div>
</div>
<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script src="${pageContext.request.contextPath}/static/js/admin.js"></script>
</body>
</html>
