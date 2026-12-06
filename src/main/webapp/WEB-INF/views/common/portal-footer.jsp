<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 企业门户底部版权栏 --%>
<footer class="portal-footer">
    <div class="portal-container">
        <div>
            <c:out value="${not empty siteConfig.site_copyright ? siteConfig.site_copyright : '© 2026 Enterprise CMS. All Rights Reserved.'}"/>
        </div>
        <c:if test="${not empty siteConfig.site_icp}">
            <div style="margin-top: 6px;">
                <c:out value="${siteConfig.site_icp}"/>
            </div>
        </c:if>
    </div>
</footer>
