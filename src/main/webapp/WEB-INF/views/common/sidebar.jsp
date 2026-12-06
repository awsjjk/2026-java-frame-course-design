<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 后台左侧动态权限导航栏（基于 Session 中 CMS_USER_MENUS 渲染，零脚本片段） --%>
<aside class="admin-sidebar">
    <div class="sidebar-brand">Enterprise CMS</div>
    <nav class="sidebar-nav">
        <c:forEach var="menu" items="${sessionScope.CMS_USER_MENUS}">
            <c:choose>
                <c:when test="${menu.menuType == 'M'}">
                    <div class="nav-group-title"><c:out value="${menu.menuName}"/></div>
                    <c:forEach var="child" items="${menu.children}">
                        <c:if test="${child.menuType == 'C' && child.isVisible == 1}">
                            <a class="nav-item ${activeMenu == child.path ? 'active' : ''}"
                               href="${pageContext.request.contextPath}${child.path}">
                                <c:out value="${child.menuName}"/>
                            </a>
                        </c:if>
                    </c:forEach>
                </c:when>
                <c:when test="${menu.menuType == 'C' && menu.isVisible == 1}">
                    <a class="nav-item ${activeMenu == menu.path ? 'active' : ''}"
                       href="${pageContext.request.contextPath}${menu.path}">
                        <c:out value="${menu.menuName}"/>
                    </a>
                </c:when>
            </c:choose>
        </c:forEach>
    </nav>
</aside>
