<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>403 - 权限不足</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/common.css">
</head>
<body>
<div class="error-page">
    <div class="error-box">
        <h1 class="error-code">403</h1>
        <p class="error-desc">
            <c:out value="${not empty errorMsg ? errorMsg : '抱歉，您没有权限访问该资源。'}"/>
        </p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/dashboard">返回工作台</a>
        <a class="btn" href="${pageContext.request.contextPath}/">返回门户首页</a>
    </div>
</div>
</body>
</html>
