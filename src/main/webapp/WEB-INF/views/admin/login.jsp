<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>后台登录 - Enterprise CMS</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/admin.css">
</head>
<body>
<div class="auth-page">
    <div class="auth-card">
        <div class="auth-brand">
            <h1>Enterprise CMS</h1>
            <p>企业级内容管理系统 · 后台安全登录</p>
        </div>

        <form id="loginForm">
            <div class="form-group">
                <label class="form-label" for="username">登录账号</label>
                <input type="text" class="form-control" id="username" name="username" required
                       autocomplete="username" placeholder="请输入用户名（如 admin / chief / editor）">
            </div>
            <div class="form-group">
                <label class="form-label" for="password">登录密码</label>
                <input type="password" class="form-control" id="password" name="password" required
                       autocomplete="current-password" placeholder="请输入登录密码">
            </div>
            <button type="submit" class="btn btn-primary" id="loginSubmitBtn" style="width:100%;padding:10px;">
                立即登录
            </button>
        </form>

        <div class="auth-footer">
            还没有账号？<a href="${pageContext.request.contextPath}/admin/register">立即注册（默认内容编辑）</a>
            <span style="margin:0 8px;">|</span>
            <a href="${pageContext.request.contextPath}/">返回门户首页</a>
        </div>

        <div class="auth-hint">
            <strong>演示账号（默认密码均为 123456）：</strong><br>
            超级管理员：<code>admin</code> &nbsp;|&nbsp; 主编/审核员：<code>chief</code> &nbsp;|&nbsp; 内容编辑：<code>editor</code>
        </div>
    </div>
</div>

<script>window.CMS_CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script>
    (function () {
        var form = document.getElementById('loginForm');
        var btn = document.getElementById('loginSubmitBtn');

        form.addEventListener('submit', function (e) {
            e.preventDefault();
            var username = document.getElementById('username').value.trim();
            var password = document.getElementById('password').value;
            if (!username || !password) {
                CmsToast.warning('请输入用户名和密码');
                return;
            }
            btn.disabled = true;
            btn.textContent = '正在登录...';
            apiPost('/api/auth/login', {
                username: username,
                password: password
            }).then(function (res) {
                CmsToast.success(res.msg || '登录成功');
                setTimeout(function () {
                    window.location.href = window.CMS_CTX + '/admin/dashboard';
                }, 400);
            }).catch(function () {
                btn.disabled = false;
                btn.textContent = '立即登录';
            });
        });
    })();
</script>
</body>
</html>
